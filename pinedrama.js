#!/usr/bin/env node
import axios from "axios";
import * as cheerio from "cheerio";
import fs from "node:fs";
import fsp from "node:fs/promises";
import path from "node:path";
import { createWriteStream } from "node:fs";

const BASE = "https://pinedrama.com";
const UA = "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/147.0.0.0 Mobile Safari/537.36";

function output(data) {
  console.log(JSON.stringify(data, null, 2));
}

function clean(text) {
  return String(text || "")
    .replace(/\s+/g, " ")
    .replace(/\u00a0/g, " ")
    .trim();
}

function absUrl(url) {
  if (!url) return null;
  try { return new URL(url, BASE).href; } catch { return url; }
}

function decodeUnicode(html) {
  return html
    .replace(/\\u0026/g, "&")
    .replace(/\\u003c/g, "<")
    .replace(/\\u003e/g, ">")
    .replace(/\\u002f/g, "/")
    .replace(/\\"/g, '"')
    .replace(/\\\\/g, "\\");
}

async function fetchHtml(url, referer = BASE + "/") {
  const res = await axios.get(url, {
    timeout: 30000,
    validateStatus: () => true,
    headers: {
      accept: "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,image/apng,*/*;q=0.8",
      referer,
      "user-agent": UA,
    },
  });
  if (res.status !== 200)
    throw new Error(`HTTP ${res.status}: ${url}`);
  return res.data;
}

async function searchDramas(query) {
  const url = query ? `${BASE}/search?q=${encodeURIComponent(query)}` : `${BASE}/search`;
  const html = await fetchHtml(url);
  const $ = cheerio.load(html);
  const items = [];

  $('a[href*="/dramas/"]').each((_, el) => {
    const a = $(el);
    const href = absUrl(a.attr("href"));
    const title = clean(a.text()) || clean(a.find("img").first().attr("alt"));
    if (!title || !href) return;
    const img = absUrl(a.closest("div").find("img").first().attr("src"));
    const cardText = clean(a.closest("div").text());
    const ratingMatch = cardText.match(/\b\d(?:\.\d)?\b/);

    items.push({ title, url: href, slug: href.split("/").pop(), image: img, rating: ratingMatch ? ratingMatch[0] : null });
  });

  return items;
}

async function dramaInfo(slug) {
  const url = `${BASE}/dramas/${slug}`;
  const html = await fetchHtml(url);
  const $ = cheerio.load(html);

  const jsonLd = [];
  $('script[type="application/ld+json"]').each((_, el) => {
    try { jsonLd.push(JSON.parse($(el).text())); } catch {}
  });

  const schema = jsonLd.find(x => x["@type"] === "TVSeries") || {};
  const title = schema.name || clean($("h1").first().text()) || slug;
  const description = clean($('meta[name="description"]').attr("content")) || clean(schema.description) || null;
  const image = absUrl(schema.image || $('meta[property="og:image"]').attr("content"));
  const genres = [];

  $('a[href*="/genres/"]').each((_, el) => {
    const name = clean($(el).text());
    const href = absUrl($(el).attr("href"));
    if (name && href && !genres.some(g => g.url === href))
      genres.push({ name, url: href });
  });

  const episodes = [];
  const decoded = decodeUnicode(html);
  const regex = /"episode_id"\s*:\s*(\d+)\s*,\s*"url"\s*:\s*"([^"]+)"/g;
  let match;
  while ((match = regex.exec(decoded)) !== null) {
    const epNum = Number(match[1]);
    if (!episodes.some(e => e.number === epNum))
      episodes.push({ number: epNum, streamUrl: match[2] });
  }

  return { title, slug, url, description, image, genres, episodeCount: episodes.length, episodes };
}

async function episodeInfo(slug, episode) {
  const url = `${BASE}/dramas/${slug}/ep${episode}`;
  const detailUrl = `${BASE}/dramas/${slug}`;
  const html = await fetchHtml(url, detailUrl);
  const $ = cheerio.load(html);

  const jsonLd = [];
  $('script[type="application/ld+json"]').each((_, el) => {
    try { jsonLd.push(JSON.parse($(el).text())); } catch {}
  });

  const schema = jsonLd.find(x => x["@type"] === "TVEpisode") || {};
  const seriesTitle = schema.partOfSeries?.name || clean($("h1").first().text()) || slug;
  const epTitle = schema.name || `Episode ${episode}`;
  const image = absUrl(schema.image || $('meta[property="og:image"]').attr("content"));
  const description = clean($('meta[name="description"]').attr("content")) || clean(schema.description) || null;

  const decoded = decodeUnicode(html);
  const regex = /"episode_id"\s*:\s*(\d+)\s*,\s*"url"\s*:\s*"([^"]+)"/g;
  let match;
  let streamUrl = null;
  while ((match = regex.exec(decoded)) !== null) {
    if (Number(match[1]) === episode) { streamUrl = match[2]; break; }
  }

  return { seriesTitle, epTitle, episode, url, image, description, streamUrl };
}

async function downloadStream(streamUrl, outputPath, retries = 3) {
  for (let attempt = 1; attempt <= retries; attempt++) {
    const res = await axios.get(streamUrl, {
      responseType: "stream",
      timeout: 180000,
      validateStatus: () => true,
      headers: {
        accept: "*/*",
        "accept-encoding": "identity;q=1, *;q=0",
        range: "bytes=0-",
        referer: BASE + "/",
        "user-agent": UA,
      },
    });

    if (![200, 206].includes(res.status)) {
      res.data?.destroy?.();
      if (res.status === 403 && attempt < retries) {
        await new Promise(r => setTimeout(r, 1000));
        continue;
      }
      throw new Error(`Download gagal: HTTP ${res.status}`);
    }

    await fsp.mkdir(path.dirname(path.resolve(outputPath)), { recursive: true });
    await fsp.unlink(outputPath).catch(() => {});

    const writer = createWriteStream(outputPath);
    await new Promise((resolve, reject) => {
      res.data.pipe(writer);
      res.data.on("error", reject);
      writer.on("finish", resolve);
      writer.on("error", reject);
    });

    const stat = await fsp.stat(outputPath);
    return { path: outputPath, size: stat.size };
  }
  throw new Error("Download gagal setelah retry");
}

async function main() {
  const args = process.argv.slice(2);
  const query = args.find(a => !a.startsWith("--"));
  const slug = args.includes("--slug") || args.includes("-s") ? args[args.indexOf(args.includes("--slug") ? "--slug" : "-s") + 1] : null;
  const episode = args.includes("--ep") || args.includes("-e") ? parseInt(args[args.indexOf(args.includes("--ep") ? "--ep" : "-e") + 1]) : null;
  const download = args.includes("--download") || args.includes("-d");
  const outputPath = args.includes("--output") || args.includes("-o") ? args[args.indexOf(args.includes("--output") ? "--output" : "-o") + 1] : null;
  const list = args.includes("--list") || args.includes("-l");
  const help = args.includes("--help") || args.includes("-h");

  if (help || args.length === 0) {
    if (!process.stdin.isTTY) {
      let input = "";
      for await (const chunk of process.stdin) input += chunk;
      input = input.trim();
      if (input) query = input;
    }
    if (!query && !slug) { printHelp(); return; }
  }

  if (help || (!query && !slug && !episode)) {
    printHelp();
    return;
  }

  if (!slug && query) {
    const results = await searchDramas(query);
    output({ Status: true, Code: 200, Input: query, Total: results.length, Results: results });
    return;
  }

  if (slug && !episode) {
    const info = await dramaInfo(slug);
    output({ Status: true, Code: 200, Input: slug, ...info });
    return;
  }

  if (slug && episode) {
    const info = await episodeInfo(slug, episode);
    if (download && info.streamUrl) {
      const out = outputPath || `${slug}-ep${episode}.mp4`;
      const dl = await downloadStream(info.streamUrl, out);
      output({ Status: true, Code: 200, Input: slug, Episode: episode, ...info, Download: dl });
    } else {
      output({ Status: true, Code: 200, Input: slug, Episode: episode, ...info });
    }
    return;
  }

  printHelp();
}

function printHelp() {
  console.log(`Usage: node pinedrama.js [options]

Commands:
  <query>                    Cari drama (tanpa flag)
  -s, --slug <slug>          Ambil info drama + daftar episode
  -e, --ep <number>          Ambil info episode tertentu
  -d, --download             Download episode (gabung dengan -e)
  -o, --output <path>        Path file output
  -l, --list                 Tampilkan daftar (default)

Examples:
  node pinedrama.js romance
  node pinedrama.js -s cooking-my-way-back-to-love
  node pinedrama.js -s cooking-my-way-back-to-love -e 2
  node pinedrama.js -s cooking-my-way-back-to-love -e 2 -d -o episode2.mp4`);
}

main().catch((err) => {
  output({ Status: false, Code: 500, Error: err.message });
  process.exit(1);
});
