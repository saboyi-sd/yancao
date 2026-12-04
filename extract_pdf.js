const fs = require('fs');
const zlib = require('zlib');
const data = fs.readFileSync('E:\\Springboot\\yancao\\temp_paper.pdf');

function findObjNum(streamPos) {
  const ctx = data.slice(Math.max(0, streamPos - 200), streamPos).toString('binary');
  const re = /(\d+) 0 obj/g;
  let m, last = null;
  while ((m = re.exec(ctx)) !== null) last = m[1];
  return last;
}

function getStreams() {
  const r = {};
  let pos = 0;
  while (pos < data.length) {
    const si = data.indexOf(Buffer.from('stream'), pos);
    if (si === -1) break;
    const obj = findObjNum(si);
    let cs = si + 6;
    while (cs < data.length && (data[cs] === 0x0D || data[cs] === 0x0A)) cs++;
    const ei = data.indexOf(Buffer.from('endstream'), cs);
    if (ei === -1) break;
    let et = ei;
    while (et > cs && (data[et-1] === 0x0D || data[et-1] === 0x0A || data[et-1] === 0x20)) et--;
    const c = data.slice(cs, et);
    if (c.length > 2 && c[0] === 0x78) {
      try { const d = zlib.inflateSync(c); if (obj) r[obj] = d.toString('binary'); }
      catch(e) { try { const d = zlib.inflateRawSync(c); if (obj) r[obj] = d.toString('binary'); } catch(e2) {} }
    }
    pos = ei + 9;
  }
  return r;
}

const streams = getStreams();

function parseCMap(s) {
  const map = {};
  const bfCharBlock = /beginbfchar\n([\s\S]*?)\nendbfchar/g;
  let block;
  while ((block = bfCharBlock.exec(s))) {
    const lines = block[1].split('\n');
    for (const line of lines) {
      const m = line.match(/<([0-9A-Fa-f]+)>\s+<([0-9A-Fa-f]+)>/);
      if (m) map[parseInt(m[1], 16)] = parseInt(m[2], 16);
    }
  }
  const bfRangeBlock = /beginbfrange\n([\s\S]*?)\nendbfrange/g;
  while ((block = bfRangeBlock.exec(s))) {
    const lines = block[1].split('\n');
    for (const line of lines) {
      const m = line.match(/<([0-9A-Fa-f]+)>\s+<([0-9A-Fa-f]+)>\s+<([0-9A-Fa-f]+)>/);
      if (m) {
        for (let c = parseInt(m[1],16), u = parseInt(m[3],16), e = parseInt(m[2],16); c <= e; c++, u++) map[c] = u;
      }
      const m2 = line.match(/<([0-9A-Fa-f]+)>\s+<([0-9A-Fa-f]+)>\s+\[([^\]]+)\]/);
      if (m2) {
        const codes = m2[3].match(/<([0-9A-Fa-f]+)>/g);
        if (codes) {
          let cid = parseInt(m2[1], 16);
          for (const ch of codes) map[cid++] = parseInt(ch.slice(1,-1), 16);
        }
      }
    }
  }
  return map;
}

const cmap = {};
for (const [k, v] of Object.entries(streams)) {
  if (v.includes('begincmap')) cmap[k] = parseCMap(v);
}

const fontCMap = {
  'F1': cmap['2162'] || {},
  'F2': cmap['2170'] || {},
  'F3': cmap['2174'] || {},
  'F4': cmap['2166'] || {},
  'F6': cmap['2179'] || {},
  'F7': cmap['2184'] || {},
};

console.log('=== CMap entries ===');
for (const [f, m] of Object.entries(fontCMap)) console.log(f + ': ' + Object.keys(m).length + ' entries');

function decode(cid, font) {
  const cm = fontCMap[font];
  if (!cm) return '';
  const uc = cm[cid];
  if (uc === undefined) return '';
  if (uc <= 0xFFFF) return String.fromCharCode(uc);
  const h = Math.floor((uc - 0x10000) / 0x400) + 0xD800;
  const l = (uc - 0x10000) % 0x400 + 0xDC00;
  return String.fromCharCode(h, l);
}

function extractText(content) {
  let result = '';
  let font = 'F1';
  content = content.replace(/%.*$/gm, '');
  const btRe = /BT([\s\S]*?)ET/g;
  let btM;
  while ((btM = btRe.exec(content))) {
    const block = btM[1];
    const fRe = /\/(F\d+)\s+[\d.]+ Tf/g;
    let fM;
    while ((fM = fRe.exec(block))) font = fM[1];
    const tjRe = /\[([\s\S]*?)\]\s*TJ/g;
    let tjM;
    while ((tjM = tjRe.exec(block))) {
      const hRe = /<([0-9A-Fa-f]+)>/g;
      let hM;
      while ((hM = hRe.exec(tjM[1]))) {
        const hs = hM[1];
        for (let i = 0; i + 4 <= hs.length; i += 4) {
          const ch = decode(parseInt(hs.substr(i,4), 16), font);
          if (ch) result += ch;
        }
      }
      const lRe = /\(([^)]*)\)/g;
      while ((lM = lRe.exec(tjM[1]))) result += lM[1];
    }
    const htRe = /<([0-9A-Fa-f]+)>\s*Tj/g;
    let htM;
    while ((htM = htRe.exec(block))) {
      const hs = htM[1];
      for (let i = 0; i + 4 <= hs.length; i += 4) {
        const ch = decode(parseInt(hs.substr(i,4), 16), font);
        if (ch) result += ch;
      }
    }
    const ltRe = /\(([^)]*)\)\s*Tj/g;
    let ltM;
    while ((ltM = ltRe.exec(block))) result += ltM[1];
    result += '\n';
  }
  return result;
}

console.log('\n============================================================');
console.log('论文文本提取结果');
console.log('============================================================\n');

const allObjs = Object.keys(streams).sort((a,b) => parseInt(a)-parseInt(b));
let pageNum = 1;
for (const obj of allObjs) {
  const content = streams[obj];
  if (content && (content.includes('BT') || content.includes('Tj') || content.includes('TJ'))) {
    const text = extractText(content);
    if (text.trim().length > 5) {
      console.log('--- 第 ' + pageNum + ' 页 (obj ' + obj + ') ---');
      console.log(text);
      console.log('');
      pageNum++;
    }
  }
}
