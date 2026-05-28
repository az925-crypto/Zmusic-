# Pembuka

pertama-tama saya ucapkan terimakasih terhadap

### rhmt 
saluran WhatsApp:
https://whatsapp.com/channel/0029VbBjyjlJ93wa6hwSWa0p
### Ditzzx
saluran WhatsApp:
https://whatsapp.com/channel/0029VbCHRSDAzNboLatr0W0o
website:
https://gist.ditzzzx.my.id/
https://gist.github.com/Ditzzx-vibecoder

yang telah manjadi insipirasi saya dalam projek ini saya mengucapkan terimakasih sebesar-besarnya kepada rhmt dan Ditzzx

# Scraper 

Daftar scraper yang tersedia:

- [`carbon.js`](#carbonjs) — Generate gambar code snippet ala Carbon.now.sh
- [`pikwy.js`](#pikwyjs) — Screenshot website via Pikwy.com
- [`deepai.js`](#deepaijs) — AI Chat & Image Generator DeepAI.org (tanpa API key)
- [`downr.js`](#downrjs) — Download video/audio dari YouTube, TikTok, Instagram, dll
- [`pinedrama.js`](#pinedramajs) — Cari & download drama/series dari Pinedrama.com

---

## carbon.js

Generate gambar code snippet dengan syntax highlighting, gaya Carbon (offline, tanpa browser).

### Install

```bash
npm install highlight.js sharp
```

### Usage

```bash
# Dari file
node carbon.js --file kode.js --theme dracula --line-numbers --output hasil

# Dari stdin (pipe)
echo 'console.log("hello")' | node carbon.js --theme nord --png > output.png

# Langsung, argumen pertama adalah file
node carbon.js example.txt -t monokai -n
```

### Contoh Terminal

```bash
$ echo 'console.log("Hello, World!");' | node carbon.js --theme dracula --line-numbers
{
  "Status": true,
  "Code": 200,
  "Input": "stdin",
  "Theme": "dracula",
  "Output": "carbon-output.svg",
  "Size": 1273
}
```

### Options

| Argumen | Short | Deskripsi | Default |
|---------|-------|-----------|---------|
| `--file` | `-f` | Path file code | `stdin` |
| `--theme` | `-t` | Nama tema | `seti` |
| `--line-numbers` | `-n` | Tampilkan nomor baris | `false` |
| `--font-size` | | Ukuran font (px) | `14` |
| `--font` | | Nama font monospace | `Hack` |
| `--output` | `-o` | Path file output | `carbon-output.{svg,png}` |
| `--png` | | Output PNG (default SVG) | `false` |
| `--list-themes` | | Tampilkan daftar tema | |
| `--list-fonts` | | Tampilkan daftar font | |

### Themes

```
seti            monokai         night-owl       material
dracula         one-dark        nord            panda-syntax
cobalt          solarized-dark  synthwave-84    verminal
vscode
```

### Output

```json
{
  "Status": true,
  "Code": 200,
  "Input": "kode.js",
  "Theme": "dracula",
  "Output": "hasil.svg",
  "Size": 12345
}
```

---

## deepai.js

Akses AI Chat & Image Generator DeepAI.org (tanpa API key/login).

### Install

```bash
npm install axios form-data
```

### Usage

```bash
# Chat dengan AI
node deepai.js -c "apa itu AI"

# Chat dengan model tertentu
node deepai.js -c "hello" -m gpt-5.2

# Generate gambar dari text
node deepai.js -t "kucing di luar angkasa" -o kucing.png

# Edit gambar dengan prompt
node deepai.js -e "ubah warna rambut jadi merah" -f foto.jpg -o hasil.png

# Pipe text via stdin
echo "halo" | node deepai.js
```

### Contoh Terminal

```bash
$ node deepai.js -c "sebutkan 3 warna dasar" --no-stream
{
  "Status": true,
  "Code": 200,
  "Input": "sebutkan 3 warna dasar",
  "Model": "standard",
  "SessionUUID": "95a49491-d6c9-4b4c-8da2-b974cd48f42c",
  "Length": 51
}

$ node deepai.js -t "pemandangan gunung" -o gunung.png
{
  "Status": true,
  "Code": 200,
  "Input": "pemandangan gunung",
  "Version": "hd",
  "Output": "gunung.png",
  "ImageUrl": "https://api.deepai.org/job-view-file/xxx/outputs/output.jpg"
}
```

### Options

| Argumen | Short | Deskripsi | Default |
|---------|-------|-----------|---------|
| `--chat` | `-c` | Kirim pesan ke AI Chat | |
| `--model` | `-m` | Model AI (standard, genius, gpt-5.2, dll) | `standard` |
| `--text` | `-t` | Generate gambar dari text prompt | |
| `--version` | `-v` | Version gambar: `standard`, `hd`, `genius`, `super_genius` | `hd` |
| `--width` | `-w` | Lebar gambar (px) | auto |
| `--height` | `-h` | Tinggi gambar (px) | auto |
| `--negative-prompt` | `-n` | Negative prompt untuk image gen | |
| `--edit` | `-e` | Edit gambar dengan text prompt | |
| `--file` | `-f` | Path file untuk image editing | |
| `--output` | `-o` | Path file output | |
| `--no-stream` | | Non-streaming output chat | |
| `--list-models` | | Tampilkan daftar model | |

### Models

```
standard        genius          super_genius    deep_research
gpt-5.2         gpt-4.1         chatgpt-4o      gemini-3.1-pro
grok-4.3        claude-opus-4.7 llama-4-scout   deepseek-v3.2
```

### Output Chat

```json
{
  "Status": true,
  "Code": 200,
  "Input": "apa itu AI",
  "Model": "standard",
  "SessionUUID": "xxx",
  "Length": 355
}
```

### Output Image

```json
{
  "Status": true,
  "Code": 200,
  "Input": "pemandangan gunung",
  "Version": "hd",
  "Output": "gunung.png",
  "ImageUrl": "https://api.deepai.org/job-view-file/xxx/outputs/output.jpg"
}
```

---

## downr.js

Download video & audio dari YouTube, TikTok, Instagram, Facebook, Twitter, dan 50+ platform via Downr.org.

### Install

```bash
npm install axios
```

### Usage

```bash
# Cari tau format yang tersedia
node downr.js https://www.youtube.com/watch?v=xxxxx

# Tampilkan semua format
node downr.js https://youtu.be/xxxx -l

# Pipe URL via stdin
echo "https://vt.tiktok.com/xxxxx" | node downr.js
```

### Options

| Argumen | Short | Deskripsi |
|---------|-------|-----------|
| `<url>` | | URL video yang ingin di download |
| `--list-formats` | `-l` | Tampilkan semua format yang tersedia |
| `--output` | `-o` | Path file output |
| `--help` | | Tampilkan help |

### Output

```json
{
  "Status": true,
  "Code": 200,
  "Input": "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
  "Title": "Rick Astley - Never Gonna Give You Up (Official Video)",
  "Source": "youtube",
  "Thumbnail": "https://i.ytimg.com/vi/dQw4w9WgXcQ/sddefault.jpg",
  "Formats": [
    { "index": 0, "quality": "mp4 (360p)", "extension": "mp4", "type": "video" },
    { "index": 1, "quality": "webm (2160p)", "extension": "webm", "type": "video" },
    { "index": 2, "quality": "mp4 (2160p)", "extension": "mp4", "type": "video" },
    ...
  ]
}
```

---

## pinedrama.js

Cari drama & download episode dari Pinedrama.com (tanpa login/API key).

### Install

```bash
npm install axios cheerio
```

### Usage

```bash
# Cari drama
node pinedrama.js romance

# Info drama + daftar episode
node pinedrama.js -s cooking-my-way-back-to-love

# Info episode tertentu
node pinedrama.js -s cooking-my-way-back-to-love -e 2

# Download episode
node pinedrama.js -s cooking-my-way-back-to-love -e 2 -d -o ep2.mp4
```

### Options

| Argumen | Short | Deskripsi |
|---------|-------|-----------|
| `<query>` | | Cari drama (tanpa flag) |
| `--slug` | `-s` | Slug/nama drama |
| `--ep` | `-e` | Nomor episode |
| `--download` | `-d` | Download video episode |
| `--output` | `-o` | Path file output |

### Output Search

```json
{
  "Status": true,
  "Total": 17,
  "Results": [
    { "title": "Resisting Mr. Lloyd", "slug": "...", "rating": "7" }
  ]
}
```

### Output Episode

```json
{
  "Status": true,
  "seriesTitle": "Cooking My Way Back to Love",
  "episode": 2,
  "streamUrl": "https://v.pinedrama.com/xxx.mp4?sign=..."
}
```

---

## pikwy.js

Screenshot website via API publik Pikwy.com (tanpa token).

### Install

```bash
npm install axios
```

### Usage

```bash
# Screenshot dasar
node pikwy.js https://example.com

# Custom ukuran & format
node pikwy.js --url https://google.com -w 1920 -h 1080 -f jpg -o google.jpg

# Full page + resolusi mobile
node pikwy.js https://en.wikipedia.org --full-page --res "375x812"

# Pipe URL via stdin
echo "https://example.com" | node pikwy.js
```

### Contoh Terminal

```bash
$ node pikwy.js https://example.com -w 640 -h 480
{
  "Status": true,
  "Code": 200,
  "Input": "https://example.com",
  "Width": 640,
  "Height": 480,
  "FullPage": false,
  "Format": "png",
  "ImageUrl": "https://api.pikwy.com/web/6a17966fb44e26005d1b8a01.png",
  "PageUrl": "https://pikwy.com/web/6a17966fb44e26005d1b8a01",
  "DownloadUrl": "https://api.pikwy.com/6a17966fb44e26005d1b8a01",
  "Date": "28.05.2026 01:12",
  "Output": "/root/scraper/screenshot.png",
  "Size": 18442
}
```

### Options

| Argumen | Short | Deskripsi | Default |
|---------|-------|-----------|---------|
| `--url` | `-u` | URL target | argumen pertama |
| `--width` | `-w` | Lebar viewport (px) | `1280` |
| `--height` | `-h` | Tinggi viewport (px) | `1024` |
| `--format` | `-f` | Format output: `jpg`, `png`, `pdf` | `png` |
| `--scale` | `-s` | Skala (%) | `100` |
| `--zoom` | `-z` | Zoom (%) | `100` |
| `--delay` | `-d` | Delay sebelum capture (ms) | `3000` |
| `--full-page` | | Screenshot full height | `false` |
| `--output` | `-o` | Path file output | `screenshot.{ext}` |
| `--resolution` | `--res` | Resolusi preset (lihat daftar) | |
| `--list-resolutions` | | Tampilkan daftar resolusi | |

### Resolusi Preset

```
320x240   640x480    800x600    1280x720
1280x1024  1600x900   1920x1080  2048x1080
3840x2160  360x640    360x740    360x760
411x731    375x812    414x896    768x1024
1024x1366
```

### Output

```json
{
  "Status": true,
  "Code": 200,
  "Input": "https://example.com",
  "Width": 1280,
  "Height": 1024,
  "FullPage": false,
  "Format": "png",
  "ImageUrl": "https://api.pikwy.com/web/xxx.png",
  "PageUrl": "https://pikwy.com/web/xxx",
  "Output": "/root/scraper/screenshot.png",
  "Size": 21769
}
```
