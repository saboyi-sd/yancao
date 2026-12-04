const fs = require("fs");
const xml = fs.readFileSync("E:\\Springboot\\yancao\\docx_content\\word\\document.xml", "utf8");

// Extract image relationships from document.xml.rels
const relsXml = fs.readFileSync("E:\\Springboot\\yancao\\docx_content\\word\\_rels\\document.xml.rels", "utf8");
const rels = {};
const re = /<Relationship\s+Id="([^"]+)"\s+Type="([^"]+)"(?:\s+Target="([^"]+)")?/g;
let m;
while ((m = re.exec(relsXml))) {
  rels[m[1]] = { type: m[2].split("/").pop(), target: m[3] };
}

// Strip XML namespaces, keep all elements with local tag names
let clean = xml;
// Replace all namespace-prefixed tags with local names
clean = clean.replace(/<\/(\w+):(\w+)/g, "</$2").replace(/<(\w+):(\w+)/g, "<$2");

// Extract paragraphs with text and images
const paraRe = /<p\b[^>]*>([\s\S]*?)<\/p>/g;
let paraNum = 0;
let para;
let fullText = "";
let currentImages = [];

// Collect all text and images in document order
while ((para = paraRe.exec(clean))) {
  paraNum++;
  const block = para[1];
  
  // Extract text from w:t elements
  let line = "";
  const tRe = /<t[^>]*>([\s\S]*?)<\/t>/g;
  let t;
  while ((t = tRe.exec(block))) {
    let txt = t[1];
    // Decode XML entities
    txt = txt.replace(/&amp;/g, "&").replace(/&lt;/g, "<").replace(/&gt;/g, ">").replace(/&quot;/g, "\"").replace(/&#39;/g, "'");
    // Handle Unicode hex escapes
    txt = txt.replace(/&#x([0-9a-fA-F]+);/g, (_, h) => String.fromCharCode(parseInt(h, 16)));
    line += txt;
  }
  line = line.trim();
  
  // Extract image references
  const imgRe = /<blip\s+[^>]*embed="([^"]+)"/g;
  let img;
  while ((img = imgRe.exec(block))) {
    const relId = img[1];
    const rel = rels[relId];
    if (rel) currentImages.push({ relId, target: rel.target });
  }
  
  // Check for equations (OLE objects)
  const oleRe = /<OLEObject\s+[^>]*r:id="([^"]+)"/g;
  let ole;
  while ((ole = oleRe.exec(block))) {
    const relId = ole[1];
    const rel = rels[relId];
    if (rel && rel.target.startsWith("embeddings/")) {
      // Skip equation objects (they're just formulas, not images)
    }
  }
  
  // Output paragraph
  if (currentImages.length > 0) {
    for (const img of currentImages) {
      fullText += "\n【图片: " + img.target + "】\n";
    }
    currentImages = [];
  }
  if (line) {
    fullText += line + "\n";
  }
}

// Write to a text file for easier consumption
fs.writeFileSync("E:\\Springboot\\yancao\\paper_text.txt", fullText, "utf8");
console.log("=== PARAGRAPH COUNT ===");
console.log(paraNum + " paragraphs total");
console.log("=== Saved to paper_text.txt ===");
console.log("=== FULL TEXT ===");
console.log(fullText);
