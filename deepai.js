#!/usr/bin/env node
import axios from "axios";
import FormData from "form-data";
import fs from "node:fs";
import path from "node:path";

const API = "https://api.deepai.org";
const UA = "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/147.0.0.0 Mobile Safari/537.36";

function output(data) {
  console.log(JSON.stringify(data, null, 2));
}

function myhashfunction(input) {
  const a = [];
  for (let b = 0; b < 64; ) {
    a[b] = 0 | (4294967296 * Math.sin(++b % Math.PI));
  }
  let d, e, f;
  const g = [(d = 1732584193), (e = 4023233417), ~d, ~e];
  const h = [];
  let l = unescape(encodeURI(input)) + "\u0080";
  let k = l.length;
  let c = (--k / 4 + 2) | 15;
  for (h[--c] = 8 * k; ~k; ) {
    h[k >> 2] |= l.charCodeAt(k) << (8 * k--);
  }
  for (let b = 0, l = 0; b < c; b += 16) {
    for (
      k = g;
      l < 64;
      k = [
        (f = k[3]),
        d +
          (((f =
            k[0] +
            [
              (d & e) | (~d & f),
              (f & d) | (~f & e),
              d ^ e ^ f,
              e ^ (d | ~f),
            ][(k = l >> 4)] +
            a[l] +
            ~~h[b | ([l, 5 * l + 1, 3 * l + 5, 7 * l][k] & 15)]) <<
            (k = [
              7, 12, 17, 22, 5, 9, 14, 20, 4, 11, 16, 23, 6, 10, 15, 21,
            ][4 * k + (l++ % 4)])) |
            (f >>> -k)),
        d,
        e,
      ]
    ) {
      d = k[1] | 0;
      e = k[2];
    }
    for (l = 4; l; ) {
      g[--l] += k[l];
    }
  }
  let result = "";
  for (let l = 0; l < 32; ) {
    result += ((g[l >> 3] >> (4 * (1 ^ l++))) & 15).toString(16);
  }
  return result.split("").reverse().join("");
}

function generateTryitKey() {
  const randomStr = Math.round(Math.random() * 100000000000).toString();
  const hash = myhashfunction(
    UA +
      myhashfunction(
        UA +
          myhashfunction(
            UA + randomStr + "hackers_become_a_little_stinkier_every_time_they_hack"
          )
      )
  );
  return `tryit-${randomStr}-${hash}`;
}

function generateUUID() {
  return "xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx".replace(/[xy]/g, (c) => {
    const r = (Math.random() * 16) | 0;
    const v = c === "x" ? r : (r & 0x3) | 0x8;
    return v.toString(16);
  });
}

async function chat(message, options = {}) {
  const { model = "standard", history = [], noStream = false, sessionUuid } = options;
  const tryitKey = generateTryitKey();
  const uuid = sessionUuid || generateUUID();

  const form = new FormData();
  form.append("chat_style", "chat");
  const messages = [...history, { role: "user", content: message }];
  form.append("chatHistory", JSON.stringify(messages));
  form.append("model", model);
  form.append("session_uuid", uuid);
  form.append("sensitivity_request_id", generateUUID());
  form.append("hacker_is_stinky", "very_stinky");
  form.append("enabled_tools", JSON.stringify(["image_generator", "image_editor"]));

  const res = await axios.post(`${API}/hacking_is_a_serious_crime`, form, {
    headers: {
      ...form.getHeaders(),
      "api-key": tryitKey,
      "user-agent": UA,
      origin: "https://deepai.org",
      referer: "https://deepai.org/chat",
    },
    responseType: "stream",
    timeout: 120000,
  });

  let fullText = "";
  for await (const chunk of res.data) {
    const str = chunk.toString();
    fullText += str;
    if (!noStream) process.stderr.write(str);
  }

  return { text: fullText, sessionUuid: uuid };
}

async function text2img(text, options = {}) {
  const { version = "hd", width, height, negativePrompt } = options;
  const tryitKey = generateTryitKey();

  const form = new FormData();
  form.append("text", text);
  form.append("image_generator_version", version);
  if (width) form.append("width", String(width));
  if (height) form.append("height", String(height));
  if (negativePrompt) form.append("negative_prompt", negativePrompt);

  const res = await axios.post(`${API}/api/text2img`, form, {
    headers: {
      ...form.getHeaders(),
      "api-key": tryitKey,
      "user-agent": UA,
      origin: "https://deepai.org",
      referer: "https://deepai.org/chat",
    },
    responseType: "json",
    timeout: 180000,
  });

  return res.data;
}

async function editImage(imagePath, prompt, options = {}) {
  const { version = "standard" } = options;
  const tryitKey = generateTryitKey();

  const form = new FormData();
  if (typeof imagePath === "string" && fs.existsSync(imagePath)) {
    form.append("image", fs.createReadStream(imagePath), {
      filename: path.basename(imagePath),
      contentType: `image/${path.extname(imagePath).slice(1)}`,
    });
  } else {
    form.append("image", imagePath);
  }
  form.append("text", prompt);
  form.append("image_generator_version", version);

  const res = await axios.post(`${API}/api/image-editor`, form, {
    headers: {
      ...form.getHeaders(),
      "api-key": tryitKey,
      "user-agent": UA,
      origin: "https://deepai.org",
      referer: "https://deepai.org/chat",
    },
    responseType: "json",
    timeout: 180000,
    maxBodyLength: Infinity,
    maxContentLength: Infinity,
  });

  return res.data;
}

async function downloadImage(url, outputPath) {
  const res = await axios({ method: "GET", url, responseType: "stream", timeout: 60000 });
  const writer = fs.createWriteStream(outputPath);
  res.data.pipe(writer);
  return new Promise((resolve, reject) => {
    writer.on("finish", resolve);
    writer.on("error", reject);
  });
}

function parseArgs() {
  const args = process.argv.slice(2);
  const opts = {};

  for (let i = 0; i < args.length; i++) {
    switch (args[i]) {
      case "--chat": case "-c": opts.chat = args[++i]; break;
      case "--model": case "-m": opts.model = args[++i]; break;
      case "--text": case "-t": opts.text = args[++i]; break;
      case "--version": case "-v": opts.version = args[++i]; break;
      case "--width": case "-w": opts.width = parseInt(args[++i]); break;
      case "--height": case "-h": opts.height = parseInt(args[++i]); break;
      case "--negative-prompt": case "-n": opts.negativePrompt = args[++i]; break;
      case "--edit": case "-e": opts.edit = args[++i]; break;
      case "--file": case "-f": opts.file = args[++i]; break;
      case "--output": case "-o": opts.output = args[++i]; break;
      case "--no-stream": opts.noStream = true; break;
      case "--list-models": opts.listModels = true; break;
      case "--help": default: opts.help = true; break;
    }
  }

  return opts;
}

function showHelp() {
  console.log(`Usage: node deepai.js [options]

Options:
  -c, --chat <text>         Kirim pesan ke AI Chat
  -m, --model <name>        Model untuk chat (default: standard)
  -t, --text <text>         Generate gambar dari text prompt
  -v, --version <version>   Version gambar: standard, hd, genius, super_genius
  -w, --width <px>          Lebar gambar
  -h, --height <px>         Tinggi gambar
  -n, --negative-prompt <t> Negative prompt
  -e, --edit <prompt>       Edit gambar dengan prompt
  -f, --file <path>         Path file untuk image editing
  -o, --output <path>       Path file output
  --no-stream               Non-streaming output untuk chat
  --list-models             Tampilkan daftar model
  --help                    Tampilkan help ini

Examples:
  node deepai.js -c "apa itu AI"
  node deepai.js -c "hello" -m gpt-5.2
  echo "halo" | node deepai.js
  node deepai.js -t "kucing di luar angkasa" -o kucing.png
  node deepai.js -e "ubah warna rambut jadi merah" -f foto.jpg -o hasil.png`);
}

const MODELS = [
  "standard", "genius", "super_genius", "deep_research",
  "gpt-5.2", "gpt-4.1", "chatgpt-4o", "gemini-3.1-pro",
  "grok-4.3", "claude-opus-4.7", "llama-4-scout", "deepseek-v3.2",
];

async function main() {
  const opts = parseArgs();

  if (opts.listModels) {
    output({ models: MODELS });
    return;
  }

  if (opts.help) {
    showHelp();
    return;
  }

  if (opts.chat) {
    const result = await chat(opts.chat, {
      model: opts.model || "standard",
      noStream: opts.noStream,
    });
    if (opts.output) fs.writeFileSync(opts.output, result.text);
    output({
      Status: true, Code: 200, Input: opts.chat,
      Model: opts.model || "standard",
      SessionUUID: result.sessionUuid, Length: result.text.length,
    });
    return;
  }

  if (opts.text) {
    const result = await text2img(opts.text, {
      version: opts.version || "hd",
      width: opts.width, height: opts.height,
      negativePrompt: opts.negativePrompt,
    });

    if (result.output_url) {
      if (opts.output) await downloadImage(result.output_url, opts.output);
      output({
        Status: true, Code: 200, Input: opts.text,
        Version: opts.version || "hd",
        Output: opts.output || result.output_url,
        ImageUrl: result.output_url,
      });
    } else {
      throw new Error("No output_url: " + JSON.stringify(result));
    }
    return;
  }

  if (opts.edit) {
    if (!opts.file) throw new Error("--file required untuk image editing");
    const result = await editImage(opts.file, opts.edit, {
      version: opts.version || "standard",
    });

    if (result.output_url) {
      if (opts.output) await downloadImage(result.output_url, opts.output);
      output({
        Status: true, Code: 200, Input: opts.file,
        Prompt: opts.edit, Output: opts.output || result.output_url,
        ImageUrl: result.output_url,
      });
    } else {
      throw new Error("No output_url: " + JSON.stringify(result));
    }
    return;
  }

  if (!process.stdin.isTTY) {
    let input = "";
    for await (const chunk of process.stdin) input += chunk;
    input = input.trim();
    if (input) {
      const result = await chat(input, { model: opts.model || "standard" });
      output({
        Status: true, Code: 200, Input: input,
        Model: opts.model || "standard",
        SessionUUID: result.sessionUuid, Length: result.text.length,
      });
      return;
    }
  }

  showHelp();
}

main().catch((err) => {
  output({
    Status: false, Code: err.response?.status || 500,
    Error: err.message, Response: err.response?.data || null,
  });
  process.exit(1);
});
