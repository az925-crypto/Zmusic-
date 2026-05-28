#!/usr/bin/env node
import axios from "axios";

const BASE = "https://downr.org";
const ANALYTICS = `${BASE}/.netlify/functions/analytics`;
const NYT = `${BASE}/.netlify/functions/nyt`;

const UA = "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/147.0.0.0 Mobile Safari/537.36";

function output(data) {
  console.log(JSON.stringify(data, null, 2));
}

function parseCookie(setCookie = []) {
  return setCookie.map(v => v.split(";")[0]).join("; ");
}

async function initSession() {
  const res = await axios.get(ANALYTICS, {
    timeout: 30000,
    validateStatus: () => true,
    responseType: "text",
    transformResponse: [v => v],
    headers: {
      accept: "*/*",
      referer: `${BASE}/`,
      "user-agent": UA,
    },
  });
  return parseCookie(res.headers["set-cookie"] || []);
}

async function submitUrl(url, cookie) {
  const res = await axios.post(NYT, { url }, {
    timeout: 60000,
    validateStatus: () => true,
    headers: {
      accept: "*/*",
      "content-type": "application/json",
      cookie,
      origin: BASE,
      referer: `${BASE}/`,
      "user-agent": UA,
    },
  });
  return { status: res.status, data: res.data };
}

function getFormats(data) {
  const formats = [];
  const list = data.medias || data.formats || [];
  if (Array.isArray(list)) {
    for (const f of list) {
      formats.push({
        url: f.url,
        quality: f.quality || f.label || "unknown",
        extension: f.extension || f.ext || "mp4",
        type: f.type || "video",
        size: f.size || f.clen || null,
        isAudio: f.is_audio || f.type === "audio",
      });
    }
  }
  return formats;
}

async function downr(url) {
  if (!url || !/^https?:\/\//i.test(url)) {
    throw new Error("URL tidak valid. Gunakan URL lengkap dengan http:// atau https://");
  }

  let cookie = await initSession();
  let result = await submitUrl(url, cookie);

  if (result.status === 403 && result.data === "user_retry_required") {
    cookie = await initSession();
    result = await submitUrl(url, cookie);
  }

  if (result.status === 429) {
    throw new Error("Too many requests. Coba lagi nanti.");
  }

  if (result.status === 403) {
    throw new Error("Access forbidden: " + (result.data || "unknown"));
  }

  if (result.data?.error) {
    throw new Error("URL tidak didukung: " + result.data.error);
  }

  const formats = getFormats(result.data);
  const title = result.data.title || result.data.video_id || "unknown";
  const source = result.data.source || "unknown";
  const thumbnail = result.data.thumbnail || null;

  return {
    title,
    source,
    thumbnail,
    url,
    formats,
    raw: result.data,
  };
}

async function main() {
  const args = process.argv.slice(2);
  const help = args.includes("--help") || args.includes("-h");

  if (help || args.length === 0) {
    if (!process.stdin.isTTY) {
      let input = "";
      for await (const chunk of process.stdin) input += chunk;
      input = input.trim();
      if (!input) { printHelp(); return; }
      const result = await downr(input);
      printResult(result);
      return;
    }
    printHelp();
    return;
  }

  const url = args.find(a => a.startsWith("http"));
  const listFormats = args.includes("--list-formats") || args.includes("-l");
  const formatIndex = args.includes("--format") || args.includes("-f");

  if (!url) throw new Error("Berikan URL video yang ingin di download");

  const result = await downr(url);

  if (listFormats) {
    output({
      Status: true,
      Code: 200,
      Input: url,
      Title: result.title,
      Source: result.source,
      Thumbnail: result.thumbnail,
      Formats: result.formats,
    });
    return;
  }

  printResult(result);
}

function printHelp() {
  console.log(`Usage: node downr.js <url> [options]

Options:
  -l, --list-formats   Tampilkan semua format yang tersedia
  -f, --format <n>     Download format ke-n (0,1,2,...)
  -o, --output <path>  Path file output
  --help               Tampilkan help ini

Examples:
  node downr.js https://www.tiktok.com/@user/video/123
  node downr.js https://youtu.be/xxxx -l
  node downr.js https://youtu.be/xxxx -f 0 -o video.mp4
  echo "https://vt.tiktok.com/xxxxx" | node downr.js`);
}

function printResult(result) {
  const formats = result.formats.map((f, i) => ({
    index: i,
    quality: f.quality,
    extension: f.extension,
    type: f.type,
    size: f.size,
    isAudio: f.isAudio,
  }));

  output({
    Status: true,
    Code: 200,
    Input: result.url,
    Title: result.title,
    Source: result.source,
    Thumbnail: result.thumbnail,
    FormatCount: result.formats.length,
    Formats: formats,
  });
}

main().catch((err) => {
  output({
    Status: false,
    Code: err.response?.status || 500,
    Error: err.message,
    Response: err.response?.data || null,
  });
  process.exit(1);
});
