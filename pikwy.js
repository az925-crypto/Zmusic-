import axios from "axios";
import fs from "node:fs";
import path from "node:path";

const API = "https://api.pikwy.com";
const UA = "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/147.0.0.0 Mobile Safari/537.36";

const RESOLUTIONS = [
  { id: "320x240", name: "320x240 (QVGA)", w: 320, h: 240 },
  { id: "640x480", name: "640x480 (VGA)", w: 640, h: 480 },
  { id: "800x600", name: "800x600 (SVGA)", w: 800, h: 600 },
  { id: "1280x720", name: "1280x720 (HD)", w: 1280, h: 720 },
  { id: "1280x1024", name: "1280x1024 (SXGA)", w: 1280, h: 1024 },
  { id: "1600x900", name: "1600x900 (HD+)", w: 1600, h: 900 },
  { id: "1920x1080", name: "1920x1080 (FHD)", w: 1920, h: 1080 },
  { id: "2048x1080", name: "2048x1080 (2K)", w: 2048, h: 1080 },
  { id: "3840x2160", name: "3840x2160 (4K UHD)", w: 3840, h: 2160 },
  { id: "360x640", name: "360x640 (Galaxy S7/S6)", w: 360, h: 640 },
  { id: "360x740", name: "360x740 (Galaxy S8/S9)", w: 360, h: 740 },
  { id: "360x760", name: "360x760 (Galaxy S10)", w: 360, h: 760 },
  { id: "411x731", name: "411x731 (Pixel 2)", w: 411, h: 731 },
  { id: "375x812", name: "375x812 (iPhone X/XS)", w: 375, h: 812 },
  { id: "414x896", name: "414x896 (iPhone XR/XS Max)", w: 414, h: 896 },
  { id: "768x1024", name: "768x1024 (iPad)", w: 768, h: 1024 },
  { id: "1024x1366", name: "1024x1366 (iPad Pro)", w: 1024, h: 1366 },
];

function output(data) {
  console.log(JSON.stringify(data, null, 2));
}

async function captureScreenshot(targetUrl, options = {}) {
  const {
    width = 1280,
    height = 1024,
    fullPage = false,
    format = "png",
    scale = 100,
    zoom = 100,
    delay = 3000,
    timeout = 60000,
    outputPath = null,
  } = options;

  if (!targetUrl || !/^https?:\/\//i.test(targetUrl)) {
    throw new Error("URL tidak valid. Berikan URL lengkap dengan http:// atau https://");
  }

  const formats = ["jpg", "png", "pdf"];
  const fmt = format.replace(/^\./, "").toLowerCase();
  if (!formats.includes(fmt)) {
    throw new Error(`Format harus salah satu dari: ${formats.join(", ")}`);
  }

  const params = {
    tkn: "125",
    d: delay,
    u: targetUrl,
    fs: fullPage ? 1 : 0,
    w: width,
    h: height,
    s: scale,
    z: zoom,
    f: fmt,
    rt: "jweb",
  };

  const res = await axios.get(API, {
    params,
    timeout,
    validateStatus: () => true,
    headers: {
      accept: "*/*",
      "user-agent": UA,
      referer: "https://pikwy.com/",
    },
  });

  if (res.status !== 200) {
    throw new Error(`API gagal: HTTP ${res.status}`);
  }

  const data = res.data;

  if (data.code) {
    throw new Error(data.mesg || `Error code: ${data.code}`);
  }

  const imageUrl = data.url_pdf || data.iurl;
  if (!imageUrl) {
    throw new Error("Tidak ada URL gambar dalam respons");
  }

  const imgRes = await axios.get(imageUrl, {
    responseType: "arraybuffer",
    timeout,
    validateStatus: () => true,
    headers: { "user-agent": UA },
  });

  if (imgRes.status !== 200) {
    throw new Error(`Gagal download gambar: HTTP ${imgRes.status}`);
  }

  const buf = Buffer.from(imgRes.data);
  const savePath = outputPath || `screenshot.${fmt === "pdf" ? "pdf" : fmt}`;

  fs.writeFileSync(savePath, buf);

  return {
    Status: true,
    Code: 200,
    Input: targetUrl,
    Width: width,
    Height: height,
    FullPage: fullPage,
    Format: fmt,
    ImageUrl: imageUrl,
    PageUrl: data.curl || null,
    DownloadUrl: data.durl || null,
    Date: data.date || null,
    Output: path.resolve(savePath),
    Size: buf.length,
  };
}

async function main() {
  const args = process.argv.slice(2);
  let targetUrl = null;
  let width = 1280;
  let height = 1024;
  let fullPage = false;
  let format = "png";
  let scale = 100;
  let zoom = 100;
  let delay = 3000;
  let outputPath = null;

  for (let i = 0; i < args.length; i++) {
    switch (args[i]) {
      case "-u":
      case "--url":
        targetUrl = args[++i];
        break;
      case "-w":
      case "--width":
        width = parseInt(args[++i]) || 1280;
        break;
      case "-h":
      case "--height":
        height = parseInt(args[++i]) || 1024;
        break;
      case "-f":
      case "--format":
        format = args[++i];
        break;
      case "-s":
      case "--scale":
        scale = parseInt(args[++i]) || 100;
        break;
      case "-z":
      case "--zoom":
        zoom = parseInt(args[++i]) || 100;
        break;
      case "--full-page":
        fullPage = true;
        break;
      case "-d":
      case "--delay":
        delay = parseInt(args[++i]) || 3000;
        break;
      case "-o":
      case "--output":
        outputPath = args[++i];
        break;
      case "--list-resolutions":
        output(RESOLUTIONS);
        return;
      case "--res":
      case "--resolution": {
        const resVal = args[++i];
        const found = RESOLUTIONS.find(
          (r) => r.id === resVal || r.name.startsWith(resVal)
        );
        if (found) {
          width = found.w;
          height = found.h;
        }
        break;
      }
      default:
        if (!targetUrl && !args[i].startsWith("-")) {
          targetUrl = args[i];
        }
    }
  }

  if (!targetUrl) {
    throw new Error(
      "Berikan URL target dengan argumen biasa atau --url <url>"
    );
  }

  const result = await captureScreenshot(targetUrl, {
    width,
    height,
    fullPage,
    format,
    scale,
    zoom,
    delay,
    outputPath,
  });

  output(result);
}

main().catch((err) => {
  output({
    Status: false,
    Code: 500,
    Error: err.message,
  });
  process.exit(1);
});
