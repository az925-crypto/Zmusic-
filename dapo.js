import axios from "axios";
import * as cheerio from "cheerio";
import crypto from "node:crypto";

const REF = "https://referensi.data.kemendikdasmen.go.id";
const API = "https://sekolah.data.kemendikdasmen.go.id/v1/sekolah-service";

const RSA_PRIV_KEY = `-----BEGIN PRIVATE KEY-----
MIIEvQIBADANBgkqhkiG9w0BAQEFAASCBKcwggSjAgEAAoIBAQCeW83KRtAuKjIA
YL0aKvrYAsrHkI4SyTGnqhvFCVoCvy2o4I80BUHfx6Hhbk36mMtYIl4bBgsBO+rR
xU7gGW+faSYbduazDBojcRVhY+Jz+hcAjlF4oXPr/mT13irEyruZ7JxGvRMo/cRt
w+jE8FZcQukQezEdf0A72td5En5i9UpePplAOVai01pFfZO1cNOYrnIkoDeANL98
uaIR+ce8nEdCXLHJjUvIKNkfy4u+nDlUuIVfA6hXUyJpb2F/Vvugxo2jH/Ybsbnl
fPageDz3LUSbp59qEnsEkhU/ZyNXmDUnrzpFnMlBXQFSSzAeE0YhST2Gob1dIjLI
q0VeruynAgMBAAECggEABNbpD5pME2puXmzrv93PY67rfoolkAppA5GNyV7ooCEy
kTDSVN8nl7dUnvyNfS/n4E4l58KEBJTNr30i/3NCN4dxnDDtNPc/jJS7TV94P14b
D4UfP/Ct3ROdseveYmblsSW2KEKapXaNPGOFJ2ZG5V6VcST//RbzTMD6iR8uZfIX
yfRGn7dyuaYv94DprIxjM7oYp/idOziO4fdYNzAzNIl7ntLTEy+V4cYS7sWS1RV5
aPZk9dI0encR+Qc+0NW5pyOYLw85CFlLhqKyMaLZTg37k//tA+moMuNEEW5MLLtm
J/AY3F9zbSds7RxASEwKAEnruElRA+/MgsKaf6weFQKBgQDPl/FMQ9ZwpzNNJ74x
qYip++/of8J7knL1YOYqkUVdW/ry59IwLgmA19zNFVGeS7UG67JD8wguTWIF+mkQ
5t+ZgapP+sMrRg0/Js5uCZYaGBCYLSkgEMigAzfynuKT/LpXA0R0eb96NksynJ0P
3tt0RnjEVtdm/YR9n0WqDPlqHQKBgQDDSNbjR9U38ewRPvQLAbzHU4It8lUcxcxB
5KoYGmAMH5FPiuf/W9G2BAIT0KMtrdS/yTuxmRTPfD+UGirpir3rapkvaFDZzS+V
clL+kP+Kx4OSdx8UJpChsa7MtSKYNplp6WrnpqEcQ7Djn/MZFTslxMEXZmgyoxXo
IfKO0lKWkwKBgQCGMcWFNHEh36PVI3Taa6pxn/AFDtmswg3YO2xuZfw+DqCZd2wz
Qv9Xr7MHS9m4B16de62AKVHHhLRyAt76UxSGCgELtKGHjsAva6mUDlRex+GqTb9B
ADiA37PB/h2f5oaaiv0sgitaGFDiBcWuJbUdZBTbbvvNkuKbxmLlO3/brQKBgAcl
PSen0zdu1LJ02T0l3SB1/8dqnI6m9ihbE5Y6MNWAujJs5LxFQdElKGZNNgtP1v8F
f/epoEdPRoxGwNc2ymg4yE4hxQOTLHCNdFf4OkF7t2a+kRaNqrEf7UN0RUXIiaiE
b/L19+Mu3uQVUDHUwwtIvb/7cUiZCw4pX9S2AWudAoGAJaXyWQh49qS5YXsKQqAZ
8usAEn2qR8P9RXERM0l430oJdVaOPKfFgBwakljnyI8BMwvoOa+0kyGzV9onRtGo
cjAVUaxZ78Ov6ddyfsReEgNvYmNVPFzEvLSvB9LL9M7xJpAEaYzP6VJZYZBGsrJS
nIFh/IyfGpJHPiQTYg8Zzfs=
-----END PRIVATE KEY-----`;

const LEVELS = {
  paud: { name: "PAUD", title: "Pendidikan Anak Usia Dini" },
  dikdas: { name: "DIKDAS", title: "Pendidikan Dasar" },
  dikmen: { name: "DIKMEN", title: "Pendidikan Menengah" },
  dikti: { name: "DIKTI", title: "Pendidikan Tinggi" },
  dikmas: { name: "DIKMAS", title: "Pendidikan Masyarakat" },
};

const PROVINCES = [
  { code: "010000", name: "DKI Jakarta" }, { code: "020000", name: "Jawa Barat" },
  { code: "030000", name: "Jawa Tengah" }, { code: "040000", name: "DI Yogyakarta" },
  { code: "050000", name: "Jawa Timur" }, { code: "060000", name: "Aceh" },
  { code: "070000", name: "Sumatera Utara" }, { code: "080000", name: "Sumatera Barat" },
  { code: "090000", name: "Riau" }, { code: "100000", name: "Sumatera Selatan" },
  { code: "110000", name: "Jambi" }, { code: "120000", name: "Lampung" },
  { code: "130000", name: "Kalimantan Barat" }, { code: "140000", name: "Kalimantan Tengah" },
  { code: "150000", name: "Kalimantan Selatan" }, { code: "160000", name: "Kalimantan Timur" },
  { code: "170000", name: "Sulawesi Utara" }, { code: "180000", name: "Sulawesi Tengah" },
  { code: "190000", name: "Sulawesi Selatan" }, { code: "200000", name: "Sulawesi Tenggara" },
  { code: "210000", name: "Maluku" }, { code: "220000", name: "Bali" },
  { code: "230000", name: "Nusa Tenggara Barat" }, { code: "240000", name: "Nusa Tenggara Timur" },
  { code: "250000", name: "Papua" }, { code: "260000", name: "Bengkulu" },
  { code: "270000", name: "Maluku Utara" }, { code: "280000", name: "Banten" },
  { code: "290000", name: "Kepulauan Bangka Belitung" }, { code: "300000", name: "Gorontalo" },
  { code: "310000", name: "Kepulauan Riau" }, { code: "320000", name: "Papua Barat" },
  { code: "330000", name: "Sulawesi Barat" }, { code: "340000", name: "Kalimantan Utara" },
  { code: "350000", name: "Luar Negeri" }, { code: "360000", name: "Papua Tengah" },
  { code: "370000", name: "Papua Selatan" }, { code: "380000", name: "Papua Pegunungan" },
  { code: "390000", name: "Papua Barat Daya" },
];

function output(data) { console.log(JSON.stringify(data, null, 2)) }

function parseTableRows($, tableId) {
  const rows = [];
  $(`#${tableId} tbody tr`).each((i, el) => {
    const cells = [];
    $(el).find("td").each((j, cell) => {
      const $cell = $(cell);
      const link = $cell.find("a").first();
      cells.push({ text: $cell.text().trim(), link: link.length ? link.attr("href") || null : null, npsn: link.length ? link.text().trim() : null });
    });
    if (cells.length) rows.push(cells);
  });
  return rows;
}

async function fetchPage(url) {
  const res = await axios.get(url, {
    headers: { "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36" },
    timeout: 15000,
  });
  return cheerio.load(res.data);
}

async function apiDecrypt(encrypted) {
  const parts = encrypted.split(".");
  const iv = Buffer.from(parts[0], "base64");
  const encryptedKey = Buffer.from(parts[1], "base64");
  const tag = Buffer.from(parts[2], "base64");
  const ciphertext = Buffer.from(parts[3], "base64");
  const aesKey = crypto.privateDecrypt(
    { key: RSA_PRIV_KEY, padding: crypto.constants.RSA_PKCS1_OAEP_PADDING, oaepHash: "sha256" },
    encryptedKey
  );
  const decipher = crypto.createDecipheriv("aes-256-gcm", aesKey, iv);
  decipher.setAuthTag(tag);
  let decrypted = decipher.update(ciphertext);
  decrypted = Buffer.concat([decrypted, decipher.final()]);
  return JSON.parse(decrypted.toString("utf8"));
}

async function apiGet(path) {
  const res = await axios.get(`${API}${path}`, {
    headers: { "User-Agent": "Mozilla/5.0" },
    timeout: 15000,
  });
  return apiDecrypt(res.data?.data || res.data);
}

async function apiPost(path, body) {
  const res = await axios.post(`${API}${path}`, body, {
    headers: { "Content-Type": "application/json" },
    timeout: 15000,
  });
  return apiDecrypt(res.data?.data || res.data);
}

async function apiSearch(keyword, page = 1, size = 10) {
  const result = await apiPost("/sekolah/cari-sekolah", { keyword, page, size });
  return { total: result?.total || 0, data: result?.data || [] };
}

async function apiDetail(sekolahId) {
  return apiGet(`/sekolah/detail/${sekolahId}`);
}

async function apiFullDetail(sekolahId) {
  return apiGet(`/sekolah/full-detail/${sekolahId}`);
}

async function apiPd(sekolahId) {
  return apiGet(`/sekolah/peserta-didik/${sekolahId}`);
}

async function apiPtk(sekolahId) {
  return apiGet(`/sekolah/ptk/${sekolahId}`);
}

async function apiRombel(sekolahId) {
  return apiGet(`/sekolah/rombongan-belajar/${sekolahId}`);
}

async function apiSarpras(sekolahId) {
  return apiGet(`/sekolah/sarana-prasarana/${sekolahId}`);
}

async function apiAkreditasi(sekolahId) {
  return apiGet(`/sekolah/akreditasi/${sekolahId}`);
}

async function searchByNpsn(npsn) {
  const $ = await fetchPage(`${REF}/pendidikan/npsn/${npsn}`);
  const uuidMatch = $.html().match(/profil-sekolah\/([A-F0-9-]{36})/);
  if (uuidMatch) {
    const sekolahId = uuidMatch[1];
    const name = $("td:contains('Nama')").next().next().text().trim();
    return { npsn, nama: name || null, sekolah_id: sekolahId };
  }
  return null;
}

async function listProvinces() {
  return { count: PROVINCES.length, provinces: PROVINCES };
}

async function listProvinceStats(level) {
  const $ = await fetchPage(`${REF}/pendidikan/${level}`);
  const rows = parseTableRows($, "table1");
  return rows.map(cells => ({
    no: cells[0]?.text || null, province: cells[1]?.text || null,
    col_a: cells[2]?.text || null, col_b: cells[3]?.text || null,
    total: cells[4]?.text || null, link: cells[1]?.link || null,
  }));
}

async function listCities(level, provCode) {
  const $ = await fetchPage(`${REF}/pendidikan/${level}/${provCode}/1`);
  const rows = parseTableRows($, "table1");
  return rows.map(cells => ({
    no: cells[0]?.text || null, city: cells[1]?.text || null,
    col_a: cells[2]?.text || null, col_b: cells[3]?.text || null,
    total: cells[4]?.text || null, link: cells[1]?.link || null,
  }));
}

async function listDistricts(level, cityCode) {
  const $ = await fetchPage(`${REF}/pendidikan/${level}/${cityCode}/2`);
  const rows = parseTableRows($, "table1");
  return rows.map(cells => ({
    no: cells[0]?.text || null, district: cells[1]?.text || null,
    col_a: cells[2]?.text || null, col_b: cells[3]?.text || null,
    total: cells[4]?.text || null, link: cells[1]?.link || null,
  }));
}

async function listSchools(level, districtCode) {
  const $ = await fetchPage(`${REF}/pendidikan/${level}/${districtCode}/3`);
  const rows = parseTableRows($, "table1");
  return rows.map(cells => ({
    no: cells[0]?.text || null, npsn: cells[1]?.npsn || cells[1]?.text || null,
    name: cells[2]?.text || null, address: cells[3]?.text || null,
    village: cells[4]?.text || null, status: cells[5]?.text || null,
    npsn_link: cells[1]?.link || null,
  }));
}

async function schoolDetail(npsn) {
  const $ = await fetchPage(`${REF}/pendidikan/npsn/${npsn}`);
  const data = {};
  $("table").each((i, table) => {
    $(table).find("tr").each((j, row) => {
      const cells = $(row).find("td");
      if (cells.length >= 4) {
        const key = $(cells[1]).text().trim().toLowerCase().replace(/\s+/g, "_");
        const val = $(cells[3]).text().trim();
        if (key && val && key !== ":" && val !== ":") data[key] = val;
      }
    });
  });
  data.npsn = npsn;
  return data;
}

async function searchReferensi(keyword) {
  const $ = await fetchPage(`${REF}/pendidikan/cari/${encodeURIComponent(keyword)}`);
  const schools = [];
  $("script").each((i, script) => {
    const text = $(script).html() || "";
    const blocks = text.split("data.push(");
    for (const block of blocks) {
      if (!block.includes("linknpsn")) continue;
      const statusM = block.match(/setatus\s*=\s*"([^"]+)"/);
      const npsnM = block.match(/\/npsn\/(\d+)/);
      const pushM = block.match(/\[(\d+),\s*linknpsn,\s*"([^"]+)",\s*"([^"]+)",\s*"([^"]+)",\s*setatus\]/);
      if (statusM && npsnM && pushM) {
        schools.push({ index: parseInt(pushM[1]) || null, npsn: npsnM[1], name: pushM[2], district: pushM[3], city: pushM[4], status: statusM[1] });
      }
    }
  });
  return schools;
}

async function main() {
  const args = process.argv.slice(2);
  let action = null, level = "dikdas", provCode = null, cityCode = null;
  let districtCode = null, keyword = null, npsn = null, sekolahId = null;
  let page = 1, size = 10;

  for (let i = 0; i < args.length; i++) {
    switch (args[i]) {
      case "--provinces": action = "provinces"; break;
      case "--province-stats": action = "province-stats"; level = args[++i] || "dikdas"; break;
      case "--cities": action = "cities"; provCode = args[++i]; level = args[++i] || "dikdas"; break;
      case "--districts": action = "districts"; cityCode = args[++i]; level = args[++i] || "dikdas"; break;
      case "--schools": action = "schools"; districtCode = args[++i]; level = args[++i] || "dikdas"; break;
      case "--npsn": action = "npsn"; npsn = args[++i]; break;
      case "--search": action = "search"; keyword = args[++i]; break;
      case "--api-search": action = "api-search"; keyword = args[++i]; break;
      case "--api-pd": action = "api-pd"; sekolahId = args[++i]; break;
      case "--api-ptk": action = "api-ptk"; sekolahId = args[++i]; break;
      case "--api-rombel": action = "api-rombel"; sekolahId = args[++i]; break;
      case "--api-sarpras": action = "api-sarpras"; sekolahId = args[++i]; break;
      case "--api-akreditasi": action = "api-akreditasi"; sekolahId = args[++i]; break;
      case "--api-detail": action = "api-detail"; sekolahId = args[++i]; break;
      case "--api-full": action = "api-full"; sekolahId = args[++i]; break;
      case "--api-all": action = "api-all"; sekolahId = args[++i]; break;
      case "--api-search-npsn": action = "api-search-npsn"; npsn = args[++i]; break;
      case "--api-all-npsn": action = "api-all-npsn"; npsn = args[++i]; break;
      case "--page": page = parseInt(args[++i]) || 1; break;
      case "--size": size = parseInt(args[++i]) || 10; break;
      case "--level": level = args[++i]; break;
      case "--help": case "-h": action = "help"; break;
    }
  }

  try {
    switch (action) {
      case "provinces": {
        const result = await listProvinces();
        output({ Status: true, Code: 200, Action: "provinces", ...result });
        break;
      }
      case "province-stats": {
        if (!LEVELS[level]) throw new Error(`Level tidak valid: ${level}`);
        const result = await listProvinceStats(level);
        output({ Status: true, Code: 200, Action: "province-stats", Level: level, count: result.length, data: result });
        break;
      }
      case "cities": {
        if (!LEVELS[level]) throw new Error(`Level tidak valid: ${level}`);
        const result = await listCities(level, provCode);
        output({ Status: true, Code: 200, Action: "cities", Level: level, Province: provCode, count: result.length, data: result });
        break;
      }
      case "districts": {
        if (!LEVELS[level]) throw new Error(`Level tidak valid: ${level}`);
        const result = await listDistricts(level, cityCode);
        output({ Status: true, Code: 200, Action: "districts", Level: level, City: cityCode, count: result.length, data: result });
        break;
      }
      case "schools": {
        if (!LEVELS[level]) throw new Error(`Level tidak valid: ${level}`);
        const result = await listSchools(level, districtCode);
        output({ Status: true, Code: 200, Action: "schools", Level: level, District: districtCode, count: result.length, data: result });
        break;
      }
      case "npsn": {
        const result = await schoolDetail(npsn);
        output({ Status: true, Code: 200, Action: "npsn", NPSN: npsn, ...result });
        break;
      }
      case "search": {
        const result = await searchReferensi(keyword);
        output({ Status: true, Code: 200, Action: "search", Keyword: keyword, count: result.length, data: result });
        break;
      }
      case "api-search": {
        const result = await apiSearch(keyword, page, size);
        output({ Status: true, Code: 200, Action: "api-search", Keyword: keyword, Page: page, Size: size, total: result.total, count: result.data.length, data: result.data });
        break;
      }
      case "api-search-npsn": {
        const result = await searchByNpsn(npsn);
        output({ Status: true, Code: 200, Action: "api-search-npsn", NPSN: npsn, found: !!result, data: result });
        break;
      }
      case "api-all-npsn": {
        const school = await searchByNpsn(npsn);
        if (!school) throw new Error(`Sekolah dengan NPSN ${npsn} tidak ditemukan`);
        sekolahId = school.sekolah_id;
        const [detail, pd, ptk, rombel, sarpras, akreditasi] = await Promise.allSettled([
          apiDetail(sekolahId), apiPd(sekolahId), apiPtk(sekolahId),
          apiRombel(sekolahId), apiSarpras(sekolahId), apiAkreditasi(sekolahId)
        ]);
        output({
          Status: true, Code: 200, Action: "api-all-npsn", NPSN: npsn, SekolahID: sekolahId,
          sekolah: detail.status === "fulfilled" ? detail.value : null,
          peserta_didik: pd.status === "fulfilled" ? pd.value : null,
          ptk: ptk.status === "fulfilled" ? ptk.value : null,
          rombongan_belajar: rombel.status === "fulfilled" ? rombel.value : null,
          sarana_prasarana: sarpras.status === "fulfilled" ? sarpras.value : null,
          akreditasi: akreditasi.status === "fulfilled" ? akreditasi.value : null,
        });
        break;
      }
      case "api-pd": {
        const result = await apiPd(sekolahId);
        output({ Status: true, Code: 200, Action: "api-pd", SekolahID: sekolahId, data: result });
        break;
      }
      case "api-ptk": {
        const result = await apiPtk(sekolahId);
        output({ Status: true, Code: 200, Action: "api-ptk", SekolahID: sekolahId, data: result });
        break;
      }
      case "api-rombel": {
        const result = await apiRombel(sekolahId);
        output({ Status: true, Code: 200, Action: "api-rombel", SekolahID: sekolahId, data: result });
        break;
      }
      case "api-sarpras": {
        const result = await apiSarpras(sekolahId);
        output({ Status: true, Code: 200, Action: "api-sarpras", SekolahID: sekolahId, data: result });
        break;
      }
      case "api-akreditasi": {
        const result = await apiAkreditasi(sekolahId);
        output({ Status: true, Code: 200, Action: "api-akreditasi", SekolahID: sekolahId, data: result });
        break;
      }
      case "api-detail": {
        const result = await apiDetail(sekolahId);
        output({ Status: true, Code: 200, Action: "api-detail", SekolahID: sekolahId, data: result });
        break;
      }
      case "api-full": {
        const result = await apiFullDetail(sekolahId);
        output({ Status: true, Code: 200, Action: "api-full", SekolahID: sekolahId, data: result });
        break;
      }
      case "api-all": {
        const [detail, pd, ptk, rombel, sarpras, akreditasi] = await Promise.allSettled([
          apiDetail(sekolahId), apiPd(sekolahId), apiPtk(sekolahId),
          apiRombel(sekolahId), apiSarpras(sekolahId), apiAkreditasi(sekolahId)
        ]);
        output({
          Status: true, Code: 200, Action: "api-all", SekolahID: sekolahId,
          sekolah: detail.status === "fulfilled" ? detail.value : null,
          peserta_didik: pd.status === "fulfilled" ? pd.value : null,
          ptk: ptk.status === "fulfilled" ? ptk.value : null,
          rombongan_belajar: rombel.status === "fulfilled" ? rombel.value : null,
          sarana_prasarana: sarpras.status === "fulfilled" ? sarpras.value : null,
          akreditasi: akreditasi.status === "fulfilled" ? akreditasi.value : null,
        });
        break;
      }
      default: {
        output({
          Status: false, Code: 400, Usage: "Node dapo.js [options]",
          "Mode HTML (referensi.data.kemendikdasmen.go.id)": {
            "--provinces": "Daftar provinsi",
            "--province-stats <level>": "Statistik provinsi per level",
            "--cities <prov_code> [level]": "Kota/kab dalam provinsi",
            "--districts <city_code> [level]": "Kecamatan dalam kota",
            "--schools <district_code> [level]": "Sekolah dalam kecamatan",
            "--npsn <npsn>": "Detail sekolah",
            "--search <keyword>": "Cari sekolah",
          },
          "Mode API (sekolah.data.kemendikdasmen.go.id)": {
            "--api-search <keyword> [--page N --size N]": "Cari sekolah via API",
            "--api-search-npsn <npsn>": "Cari sekolah by NPSN via API",
            "--api-pd <sekolah_id>": "Data peserta didik (agregat)",
            "--api-ptk <sekolah_id>": "Data PTK/guru",
            "--api-rombel <sekolah_id>": "Data rombongan belajar",
            "--api-sarpras <sekolah_id>": "Data sarana prasarana",
            "--api-akreditasi <sekolah_id>": "Data akreditasi",
            "--api-detail <sekolah_id>": "Detail sekolah",
            "--api-full <sekolah_id>": "Full detail sekolah",
            "--api-all <sekolah_id>": "Semua data sekolah",
            "--api-all-npsn <npsn>": "Semua data by NPSN (cari otomatis)",
          },
          Catatan: "Data peserta didik berupa agregat (jumlah per tingkat/gender/usia/agama). Data individu (nama, NIK, NISN) hanya tersedia di dapo.kemendikdasmen.go.id dengan login.",
        });
      }
    }
  } catch (err) {
    output({ Status: false, Code: 500, Error: err.message });
    process.exit(1);
  }
}

main();
