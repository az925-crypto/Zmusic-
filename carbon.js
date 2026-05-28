import hljs from "highlight.js";
import fs from "node:fs";
import path from "node:path";
import sharp from "sharp";

const FONTS = [
  { id: "Anonymous Pro", name: "Anonymous Pro" },
  { id: "Cascadia Code", name: "Cascadia Code" },
  { id: "Fantasque Sans Mono", name: "Fantasque Sans Mono" },
  { id: "Fira Code", name: "Fira Code" },
  { id: "Hack", name: "Hack" },
  { id: "IBM Plex Mono", name: "IBM Plex Mono" },
  { id: "Inconsolata", name: "Inconsolata" },
  { id: "JetBrains Mono", name: "JetBrains Mono" },
  { id: "Monoid", name: "Monoid" },
  { id: "Source Code Pro", name: "Source Code Pro" },
  { id: "Space Mono", name: "Space Mono" },
  { id: "Ubuntu Mono", name: "Ubuntu Mono" },
];

const THEMES = [
  {
    id: "seti",
    name: "Seti",
    bg: "#151718",
    fg: "#CFD2D1",
    colors: {
      keyword: "#e6cd69",
      string: "#55b5db",
      number: "#cd3f45",
      comment: "#41535b",
      built_in: "#9fca56",
      literal: "#e6cd69",
      type: "#a074c4",
      attr: "#9fca56",
      attribute: "#9fca56",
      "selector-tag": "#55b5db",
      meta: "#55b5db",
      title: "#55b5db",
      section: "#9fca56",
      name: "#55b5db",
      variable: "#55b5db",
      "template-variable": "#55b5db",
      regexp: "#55b5db",
      link: "#55b5db",
      symbol: "#cd3f45",
      bullet: "#9fca56",
      code: "#a074c4",
      formula: "#cd3f45",
      addition: "#55b5db",
      deletion: "#cd3f45",
      emphasis: "#41535b",
      strong: "#e6cd69",
      operator: "#9fca56",
      property: "#a074c4",
      "selector-class": "#a074c4",
      "selector-id": "#a074c4",
      doctag: "#e6cd69",
      tag: "#55b5db",
    },
  },
  {
    id: "dracula",
    name: "Dracula",
    bg: "#282a36",
    fg: "#f8f8f2",
    colors: {
      keyword: "#ff79c6",
      string: "#f1fa8c",
      number: "#bd93f9",
      comment: "#6272a4",
      built_in: "#50fa7b",
      literal: "#ff79c6",
      type: "#ffb86c",
      attr: "#50fa7b",
      attribute: "#50fa7b",
      "selector-tag": "#ff79c6",
      meta: "#f8f8f2",
      title: "#50fa7b",
      section: "#50fa7b",
      name: "#ff79c6",
      variable: "#50fa7b",
      "template-variable": "#50fa7b",
      regexp: "#f1fa8c",
      link: "#ff79c6",
      symbol: "#bd93f9",
      bullet: "#50fa7b",
      code: "#66d9ef",
      formula: "#bd93f9",
      addition: "#50fa7b",
      deletion: "#ff79c6",
      emphasis: "#6272a4",
      strong: "#ff79c6",
      operator: "#ff79c6",
      property: "#66d9ef",
      "selector-class": "#ffb86c",
      "selector-id": "#ffb86c",
      doctag: "#ff79c6",
      tag: "#ff79c6",
    },
  },
  {
    id: "monokai",
    name: "Monokai",
    bg: "#272822",
    fg: "#f8f8f2",
    colors: {
      keyword: "#f92672",
      string: "#e6db74",
      number: "#ae81ff",
      comment: "#75715e",
      built_in: "#a6e22e",
      literal: "#f92672",
      type: "#66d9ef",
      attr: "#a6e22e",
      attribute: "#a6e22e",
      "selector-tag": "#bc6283",
      meta: "#75715e",
      title: "#fd971f",
      section: "#a6e22e",
      name: "#bc6283",
      variable: "#f8f8f2",
      "template-variable": "#f8f8f2",
      regexp: "#e6db74",
      link: "#f92672",
      symbol: "#ae81ff",
      bullet: "#a6e22e",
      code: "#66d9ef",
      formula: "#ae81ff",
      addition: "#a6e22e",
      deletion: "#f92672",
      emphasis: "#75715e",
      strong: "#f92672",
      operator: "#f8f8f2",
      property: "#a6e22e",
      "selector-class": "#66d9ef",
      "selector-id": "#66d9ef",
      doctag: "#f92672",
      tag: "#bc6283",
    },
  },
  {
    id: "one-dark",
    name: "One Dark",
    bg: "#282c34",
    fg: "#abb2bf",
    colors: {
      keyword: "#c678dd",
      string: "#98c379",
      number: "#d19a66",
      comment: "#5c6370",
      built_in: "#e5c07b",
      literal: "#c678dd",
      type: "#e5c07b",
      attr: "#d19a66",
      attribute: "#d19a66",
      "selector-tag": "#e06c75",
      meta: "#abb2bf",
      title: "#61afef",
      section: "#e06c75",
      name: "#e06c75",
      variable: "#e06c75",
      "template-variable": "#e06c75",
      regexp: "#98c379",
      link: "#c678dd",
      symbol: "#d19a66",
      bullet: "#98c379",
      code: "#56b6c2",
      formula: "#d19a66",
      addition: "#98c379",
      deletion: "#e06c75",
      emphasis: "#5c6370",
      strong: "#c678dd",
      operator: "#56b6c2",
      property: "#56b6c2",
      "selector-class": "#e5c07b",
      "selector-id": "#e5c07b",
      doctag: "#c678dd",
      tag: "#e06c75",
    },
  },
  {
    id: "night-owl",
    name: "Night Owl",
    bg: "#011627",
    fg: "#abb2bf",
    colors: {
      keyword: "#c792ea",
      string: "#ecc48d",
      number: "#F78C6C",
      comment: "#5c6370",
      built_in: "#82AAFF",
      literal: "#c792ea",
      type: "#c792ea",
      attr: "#F78C6C",
      attribute: "#F78C6C",
      "selector-tag": "#7fdbca",
      meta: "#7fdbca",
      title: "#82AAFF",
      section: "#82AAFF",
      name: "#82AAFF",
      variable: "#82AAFF",
      "template-variable": "#82AAFF",
      regexp: "#ecc48d",
      link: "#c792ea",
      symbol: "#F78C6C",
      bullet: "#ecc48d",
      code: "#fff",
      formula: "#F78C6C",
      addition: "#ecc48d",
      deletion: "#F78C6C",
      emphasis: "#5c6370",
      strong: "#c792ea",
      operator: "#c792ea",
      property: "#fff",
      "selector-class": "#fff",
      "selector-id": "#fff",
      doctag: "#c792ea",
      tag: "#7fdbca",
    },
  },
  {
    id: "nord",
    name: "Nord",
    bg: "#2e3440",
    fg: "#d8dee9",
    colors: {
      keyword: "#81A1C1",
      string: "#A3BE8C",
      number: "#B48EAD",
      comment: "#4C566A",
      built_in: "#88C0D0",
      literal: "#81A1C1",
      type: "#88C0D0",
      attr: "#8FBCBB",
      attribute: "#8FBCBB",
      "selector-tag": "#81A1C1",
      meta: "#81A1C1",
      title: "#88C0D0",
      section: "#88C0D0",
      name: "#81A1C1",
      variable: "#88C0D0",
      "template-variable": "#88C0D0",
      regexp: "#A3BE8C",
      link: "#81A1C1",
      symbol: "#B48EAD",
      bullet: "#A3BE8C",
      code: "#d8dee9",
      formula: "#B48EAD",
      addition: "#A3BE8C",
      deletion: "#B48EAD",
      emphasis: "#4C566A",
      strong: "#81A1C1",
      operator: "#81A1C1",
      property: "#d8dee9",
      "selector-class": "#88C0D0",
      "selector-id": "#88C0D0",
      doctag: "#81A1C1",
      tag: "#81A1C1",
    },
  },
  {
    id: "solarized-dark",
    name: "Solarized (Dark)",
    bg: "#002b36",
    fg: "#839496",
    colors: {
      keyword: "#cb4b16",
      string: "#859900",
      number: "#d33682",
      comment: "#586e75",
      built_in: "#2aa198",
      literal: "#cb4b16",
      type: "#6c71c4",
      attr: "#2aa198",
      attribute: "#2aa198",
      "selector-tag": "#93a1a1",
      meta: "#859900",
      title: "#2aa198",
      section: "#2aa198",
      name: "#93a1a1",
      variable: "#839496",
      "template-variable": "#839496",
      regexp: "#859900",
      link: "#cb4b16",
      symbol: "#d33682",
      bullet: "#859900",
      code: "#6c71c4",
      formula: "#d33682",
      addition: "#859900",
      deletion: "#cb4b16",
      emphasis: "#586e75",
      strong: "#cb4b16",
      operator: "#6c71c4",
      property: "#2aa198",
      "selector-class": "#6c71c4",
      "selector-id": "#6c71c4",
      doctag: "#cb4b16",
      tag: "#93a1a1",
    },
  },
  {
    id: "material",
    name: "Material",
    bg: "#263238",
    fg: "#e9eded",
    colors: {
      keyword: "#c792ea",
      string: "#C3E88D",
      number: "#F77669",
      comment: "#546E7A",
      built_in: "#FFCB6B",
      literal: "#c792ea",
      type: "#DECB6B",
      attr: "#FFCB6B",
      attribute: "#FFCB6B",
      "selector-tag": "#ff5370",
      meta: "#80CBC4",
      title: "#82B1FF",
      section: "#82B1FF",
      name: "#ff5370",
      variable: "#82B1FF",
      "template-variable": "#82B1FF",
      regexp: "#C3E88D",
      link: "#c792ea",
      symbol: "#F77669",
      bullet: "#C3E88D",
      code: "#80CBAE",
      formula: "#F77669",
      addition: "#C3E88D",
      deletion: "#ff5370",
      emphasis: "#546E7A",
      strong: "#c792ea",
      operator: "#e9eded",
      property: "#80CBAE",
      "selector-class": "#DECB6B",
      "selector-id": "#DECB6B",
      doctag: "#c792ea",
      tag: "#ff5370",
    },
  },
  {
    id: "panda-syntax",
    name: "Panda",
    bg: "#292A2B",
    fg: "#E6E6E6",
    colors: {
      keyword: "#FF75B5",
      string: "#19F9D8",
      number: "#FFB86C",
      comment: "#676B79",
      built_in: "#FFB86C",
      literal: "#FF75B5",
      type: "#b084eb",
      attr: "#ffb86c",
      attribute: "#ffb86c",
      "selector-tag": "#ff2c6d",
      meta: "#b084eb",
      title: "#ffb86c",
      section: "#ffb86c",
      name: "#ff2c6d",
      variable: "#ffb86c",
      "template-variable": "#ffb86c",
      regexp: "#19F9D8",
      link: "#FF75B5",
      symbol: "#FFB86C",
      bullet: "#19F9D8",
      code: "#f3f3f3",
      formula: "#FFB86C",
      addition: "#19F9D8",
      deletion: "#FF75B5",
      emphasis: "#676B79",
      strong: "#FF75B5",
      operator: "#f3f3f3",
      property: "#f3f3f3",
      "selector-class": "#ff9ac1",
      "selector-id": "#ff9ac1",
      doctag: "#FF75B5",
      tag: "#ff2c6d",
    },
  },
  {
    id: "cobalt",
    name: "Cobalt",
    bg: "#002240",
    fg: "#fff",
    colors: {
      keyword: "#ffee80",
      string: "#3ad900",
      number: "#ff80e1",
      comment: "#08f",
      built_in: "#ff80e1",
      literal: "#ffee80",
      type: "#ff9d00",
      attr: "#ff80e1",
      attribute: "#ff80e1",
      "selector-tag": "#9effff",
      meta: "#ff9d00",
      title: "#fff",
      section: "#fff",
      name: "#9effff",
      variable: "#9effff",
      "template-variable": "#9effff",
      regexp: "#3ad900",
      link: "#ffee80",
      symbol: "#ff80e1",
      bullet: "#3ad900",
      code: "#fff",
      formula: "#ff80e1",
      addition: "#3ad900",
      deletion: "#ff80e1",
      emphasis: "#08f",
      strong: "#ffee80",
      operator: "#fff",
      property: "#fff",
      "selector-class": "#fff",
      "selector-id": "#fff",
      doctag: "#ffee80",
      tag: "#9effff",
    },
  },
  {
    id: "synthwave-84",
    name: "SynthWave '84",
    bg: "#2b213a",
    fg: "#b6b1b1",
    colors: {
      keyword: "#f4eee4",
      string: "#ff8b39",
      number: "#f97e72",
      comment: "#6d77b3",
      built_in: "#ff8b39",
      literal: "#f4eee4",
      type: "#f4eee4",
      attr: "#fff5f6",
      attribute: "#fff5f6",
      "selector-tag": "#f92aad",
      meta: "#ff8b39",
      title: "#fdfdfd",
      section: "#fdfdfd",
      name: "#f92aad",
      variable: "#f92aad",
      "template-variable": "#f92aad",
      regexp: "#ff8b39",
      link: "#f4eee4",
      symbol: "#f97e72",
      bullet: "#ff8b39",
      code: "#fdfdfd",
      formula: "#f97e72",
      addition: "#ff8b39",
      deletion: "#f92aad",
      emphasis: "#6d77b3",
      strong: "#f4eee4",
      operator: "#f4eee4",
      property: "#fdfdfd",
      "selector-class": "#fff5f6",
      "selector-id": "#fff5f6",
      doctag: "#f4eee4",
      tag: "#f92aad",
    },
  },
  {
    id: "verminal",
    name: "Verminal",
    bg: "#000000",
    fg: "#fff",
    colors: {
      keyword: "#9AE1FF",
      string: "#98c379",
      number: "#d19a66",
      comment: "#5c6370",
      built_in: "#34B7FF",
      literal: "#9AE1FF",
      type: "#34B7FF",
      attr: "#d19a66",
      attribute: "#d19a66",
      "selector-tag": "#e06c75",
      meta: "#abb2bf",
      title: "#34B7FF",
      section: "#34B7FF",
      name: "#e06c75",
      variable: "#ff9ba3",
      "template-variable": "#ff9ba3",
      regexp: "#98c379",
      link: "#9AE1FF",
      symbol: "#d19a66",
      bullet: "#98c379",
      code: "#0af",
      formula: "#d19a66",
      addition: "#98c379",
      deletion: "#e06c75",
      emphasis: "#5c6370",
      strong: "#9AE1FF",
      operator: "#FA78C3",
      property: "#0af",
      "selector-class": "#fff",
      "selector-id": "#fff",
      doctag: "#9AE1FF",
      tag: "#e06c75",
    },
  },
  {
    id: "vscode",
    name: "VSCode",
    bg: "#1E1E1E",
    fg: "#D4D4D4",
    colors: {
      keyword: "#C586C0",
      string: "#CE9178",
      number: "#B5CEA8",
      comment: "#6A9955",
      built_in: "#DCDCAA",
      literal: "#C586C0",
      type: "#DCDCAA",
      attr: "#d19a66",
      attribute: "#d19a66",
      "selector-tag": "#569cd6",
      meta: "#D4D4D4",
      title: "#DCDCAA",
      section: "#569cd6",
      name: "#569cd6",
      variable: "#9CDCFE",
      "template-variable": "#9CDCFE",
      regexp: "#CE9178",
      link: "#C586C0",
      symbol: "#B5CEA8",
      bullet: "#CE9178",
      code: "#D4D4D4",
      formula: "#B5CEA8",
      addition: "#CE9178",
      deletion: "#569cd6",
      emphasis: "#6A9955",
      strong: "#C586C0",
      operator: "#D4D4D4",
      property: "#DCDCAA",
      "selector-class": "#DCDCAA",
      "selector-id": "#DCDCAA",
      doctag: "#C586C0",
      tag: "#569cd6",
    },
  },
];

function output(data) {
  console.log(JSON.stringify(data, null, 2));
}

function escapeXml(str) {
  return String(str)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&apos;");
}

function escapeHtml(str) {
  return String(str)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;");
}

function parseHighlightedLine(line, theme) {
  const parts = [];
  let i = 0;
  const stack = [];

  while (i < line.length) {
    if (line[i] === "<") {
      if (line.startsWith("</span>", i)) {
        stack.pop();
        i += 7;
      } else if (line.startsWith("<span ", i)) {
        const closeIdx = line.indexOf(">", i);
        if (closeIdx > 0) {
          const tagContent = line.slice(i + 6, closeIdx);
          const clsMatch = tagContent.match(/class="([^"]+)"/);
          const cls = clsMatch ? clsMatch[1].replace(/^hljs-/, "") : "";
          stack.push(cls);
          i = closeIdx + 1;
        } else {
          i++;
        }
      } else {
        i++;
      }
    } else {
      let end = i;
      while (end < line.length && line[end] !== "<") end++;
      const text = line.slice(i, end);
      if (text) {
        const cls = stack.length > 0 ? stack[stack.length - 1] : "";
        const color = cls && theme.colors[cls] ? theme.colors[cls] : null;
        parts.push({ text, cls, color });
      }
      i = end;
    }
  }

  return parts;
}

function generateSvg(code, themeId, fontSize, fontFamily, lineNumbers) {
  const theme = THEMES.find(t => t.id === themeId) || THEMES[0];
  const fs = parseInt(fontSize) || 14;
  const lineH = fs * 1.33;
  const paddingH = 48;
  const paddingV = 48;
  const bgColor = theme.bg;

  const result = hljs.highlightAuto(code);
  const rawLines = result.value.split("\n");
  const numLines = rawLines.length;

  const maxLineNum = String(numLines).length;
  const lineNumWidth = lineNumbers ? (maxLineNum * fs * 0.65 + 16) : 0;

  const parsedLines = rawLines.map(line => parseHighlightedLine(line, theme));

  const longestLine = parsedLines.reduce((max, parts) => {
    const plainLen = parts.reduce((s, p) => s + p.text.length, 0);
    return Math.max(max, plainLen);
  }, 0);
  const charWidth = fs * 0.61;
  const maxContentWidth = Math.max(longestLine * charWidth, 200);
  const svgWidth = Math.ceil(maxContentWidth + lineNumWidth + paddingH * 2 + 16);
  const svgHeight = Math.ceil(numLines * lineH + paddingV * 2 + 32);

  const genLines = parsedLines.map((parts, idx) => {
    const y = paddingV + 32 + idx * lineH + fs * 0.85;
    let res = "";
    if (lineNumbers) {
      res += `<text x="${paddingH + lineNumWidth - 8}" y="${y}" text-anchor="end" fill="${theme.fg}" opacity="0.4" font-size="${fs}" font-family="${fontFamily},monospace">${idx + 1}</text>`;
    }
    res += `<text x="${paddingH + lineNumWidth + 8}" y="${y}" fill="${theme.fg}" font-size="${fs}" font-family="${fontFamily},monospace">`;
    if (parts.length === 0) {
      res += "<tspan> </tspan>";
    } else {
      for (const p of parts) {
        const fill = p.color ? ` fill="${p.color}"` : "";
        res += `<tspan${fill}>${escapeXml(p.text)}</tspan>`;
      }
    }
    res += "</text>";
    return res;
  }).join("\n");

  const svg = `<?xml version="1.0" encoding="UTF-8"?>
<svg xmlns="http://www.w3.org/2000/svg" width="${svgWidth}" height="${svgHeight}" viewBox="0 0 ${svgWidth} ${svgHeight}">
  <defs>
    <filter id="shadow">
      <feDropShadow dx="0" dy="20" stdDeviation="34" flood-color="#000" flood-opacity="0.55"/>
    </filter>
  </defs>

  <rect width="${svgWidth}" height="${svgHeight}" rx="0" fill="${bgColor}"/>

  <g filter="url(#shadow)">
    <rect x="${paddingH}" y="${paddingV}" width="${svgWidth - paddingH * 2}" height="${svgHeight - paddingV * 2}" rx="6" fill="${bgColor}"/>
    <g transform="translate(${paddingH}, ${paddingV})">
      <circle cx="16" cy="20" r="6" fill="#ff5f56"/>
      <circle cx="34" cy="20" r="6" fill="#ffbd2e"/>
      <circle cx="52" cy="20" r="6" fill="#37b589"/>
      <text x="70" y="26" fill="${theme.fg}" opacity="0.3" font-size="12" font-family="${fontFamily},monospace">index.js</text>
    </g>
    <line x1="${paddingH}" y1="${paddingV + 44}" x2="${svgWidth - paddingH}" y2="${paddingV + 44}" stroke="${theme.fg}" stroke-opacity="0.08" stroke-width="1"/>
  </g>

  ${genLines}
</svg>`;

  return svg;
}

async function main() {
  const args = process.argv.slice(2);
  let inputFile = null;
  let theme = "seti";
  let fontSize = 14;
  let fontFamily = "Hack";
  let lineNumbers = false;
  let outputFormat = "svg";
  let outputPath = null;

  for (let i = 0; i < args.length; i++) {
    switch (args[i]) {
      case "-f":
      case "--file":
        inputFile = args[++i];
        break;
      case "-t":
      case "--theme":
        theme = args[++i];
        break;
      case "--list-themes":
        output(THEMES.map(t => ({ id: t.id, name: t.name })));
        return;
      case "--list-fonts":
        output(FONTS);
        return;
      case "--font-size":
        fontSize = parseInt(args[++i]) || 14;
        break;
      case "--font":
        fontFamily = args[++i];
        break;
      case "-n":
      case "--line-numbers":
        lineNumbers = true;
        break;
      case "-o":
      case "--output":
        outputPath = args[++i];
        break;
      case "--png":
        outputFormat = "png";
        break;
      default:
        if (!inputFile && !args[i].startsWith("-")) {
          inputFile = args[i];
        }
    }
  }

  let code = "";
  if (inputFile) {
    code = fs.readFileSync(inputFile, "utf8");
  } else {
    const stdin = fs.readFileSync("/dev/stdin", "utf8").trim();
    if (!stdin) {
      throw new Error("Tidak ada input. Berikan file dengan --file atau pipe code via stdin.");
    }
    code = stdin;
  }

  const svg = generateSvg(code, theme, fontSize, fontFamily, lineNumbers);

  if (!outputPath) {
    outputPath = `carbon-output.${outputFormat}`;
  } else {
    const ext = path.extname(outputPath).toLowerCase();
    if (!ext) {
      outputPath += "." + outputFormat;
    } else {
      outputFormat = ext.replace(".", "");
    }
  }

  if (outputFormat === "png") {
    const pngBuf = await sharp(Buffer.from(svg)).png().toBuffer();
    fs.writeFileSync(outputPath, pngBuf);
    output({
      Status: true,
      Code: 200,
      Input: inputFile || "stdin",
      Theme: theme,
      Output: outputPath,
      Size: pngBuf.length,
    });
  } else {
    const svgPath = outputPath.replace(/\.\w+$/, ".svg");
    fs.writeFileSync(svgPath, svg);
    output({
      Status: true,
      Code: 200,
      Input: inputFile || "stdin",
      Theme: theme,
      Output: svgPath,
      Size: Buffer.byteLength(svg, "utf8"),
    });
  }
}

main().catch(err => {
  output({
    Status: false,
    Code: 500,
    Error: err.message,
  });
  process.exit(1);
});
