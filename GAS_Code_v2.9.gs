/**
 * SRF Riset Kompetitor -> Folder per Produk + Strategi Otomatis PER FOLDER + Endpoint GET untuk APK & Dashboard (v2.9)
 * Kompatibel penuh dengan:
 * - Ekstensi Chrome SRF Riset v3.0 (Full Dashboard Explorer + Floating Folder Selector)
 * - Ekstensi Chrome v2.4 (doPost default ke tab RISET)
 * - Ekstensi Chrome SRF Riset v3.3 (Antrean Link HP -> Buka 1-Klik)
 * - APK SRF Riset Studio v1.2 (Share Intent dari TikTok Shop/Shopee/Lazada -> tab ANTRIAN)
 */

const SHEET_RISET = 'RISET';
const SHEET_STRATEGI = 'STRATEGI';
const SHEET_ANTRIAN = 'ANTRIAN';
const ANTRIAN_HEADERS = ['Tanggal', 'Platform', 'Folder Tujuan', 'URL', 'Catatan', 'Status'];
const API_KEY = ''; // kosongkan '' = tanpa kunci, atau isi misal 'SRF'

const HEADERS = [
  'Tanggal', 'Platform', 'Toko', 'Judul Produk',
  'Harga', 'Terjual / Penilaian', 'Rating',
  'Deskripsi Produk', 'Ulasan Produk', 'Angle / Catatan', 'URL'
];

function onOpen() {
  SpreadsheetApp.getUi()
    .createMenu('SRF Riset')
    .addItem('⚡ Racik Strategi (Tab Aktif Ini)', 'racikStrategiTabAktif')
    .addItem('⚡ Racik Strategi Semua Folder', 'racikStrategiSemua')
    .addItem('📦 Arsipkan Riset → Mulai Baru', 'arsipkanPrompt')
    .addToUi();
}

function cleanTabName(name) {
  let n = String(name || '').trim().replace(/[\[\]\:\*\?\/\\]/g, ' ').replace(/\s+/g, ' ').trim();
  if (n.length > 80) n = n.slice(0, 80).trim();
  return n;
}

function getOrCreateFolderSheet(ss, folderName) {
  const target = cleanTabName(folderName) || SHEET_RISET;
  let sh = ss.getSheetByName(target);
  if (!sh) {
    sh = ss.insertSheet(target);
    sh.appendRow(HEADERS);
    sh.getRange(1, 1, 1, HEADERS.length).setFontWeight('bold');
  }
  return sh;
}

function arsipkanPrompt() {
  const ui = SpreadsheetApp.getUi();
  const res = ui.prompt(
    'Arsipkan Riset',
    'Masukkan nama produk untuk arsip (contoh: Sandal Bear):',
    ui.ButtonSet.OK_CANCEL
  );
  if (res.getSelectedButton() !== ui.Button.OK) return;
  const nama = res.getResponseText().trim();
  const hasil = arsipkanRiset(nama);
  ui.alert(hasil.ok ? 'Berhasil diarsipkan ke: ' + hasil.tab : 'Gagal: ' + hasil.error);
}

function arsipkanRiset(namaProduk) {
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  const src = ss.getSheetByName(SHEET_RISET);
  if (!src || src.getLastRow() < 2) {
    return { ok: false, error: 'Tab RISET masih kosong.' };
  }
  const cleanName = cleanTabName(namaProduk) || ('Sesi ' + Utilities.formatDate(new Date(), ss.getSpreadsheetTimeZone(), 'dd-MM HH.mm'));
  let targetName = 'ARSIP - ' + cleanName;
  let suffix = 2;
  while (ss.getSheetByName(targetName)) {
    targetName = 'ARSIP - ' + cleanName + ' (' + suffix + ')';
    suffix++;
  }
  const copy = src.copyTo(ss);
  copy.setName(targetName);

  if (src.getLastRow() > 1) {
    src.deleteRows(2, src.getLastRow() - 1);
  }
  const strat = ss.getSheetByName(SHEET_STRATEGI);
  if (strat) strat.clear();

  return { ok: true, tab: targetName };
}

function daftarTabRiset(ss) {
  return ss.getSheets()
    .filter(s => {
      const n = s.getName();
      if (n === SHEET_STRATEGI || n.indexOf('STRATEGI - ') === 0 || n === SHEET_ANTRIAN) return false;
      if (n === SHEET_RISET || n.indexOf('ARSIP - ') === 0) return true;
      try {
        const d1 = String(s.getRange(1, 4).getValue() || '').toLowerCase();
        return d1.indexOf('judul') !== -1;
      } catch (_) {
        return false;
      }
    })
    .map(s => s.getName());
}

function readSheetItems(sh) {
  const items = [];
  if (!sh) return items;
  const last = sh.getLastRow();
  if (last < 2) return items;
  const vals = sh.getRange(2, 1, last - 1, 11).getDisplayValues();
  for (let i = 0; i < vals.length; i++) {
    const r = vals[i];
    if (!String(r[3] || '').trim()) continue;
    items.push({
      tanggal: r[0] || '',
      platform: r[1] || '',
      store: r[2] || '',
      title: r[3] || '',
      price: r[4] || '',
      sold: r[5] || '',
      rating: r[6] || '',
      description: r[7] || '',
      reviews: r[8] || '',
      notes: r[9] || '',
      url: r[10] || ''
    });
  }
  return items;
}

function detectPlatformFromUrl(url) {
  const u = String(url || '').toLowerCase();
  if (u.indexOf('tiktok.com') !== -1 || u.indexOf('tokopedia.com/tiktok') !== -1) return 'TikTok Shop';
  if (u.indexOf('shopee.') !== -1 || u.indexOf('shp.ee') !== -1) return 'Shopee';
  if (u.indexOf('tokopedia.com') !== -1 || u.indexOf('tkp.me') !== -1) return 'Tokopedia';
  if (u.indexOf('lazada.') !== -1 || u.indexOf('lzd.co') !== -1) return 'Lazada';
  return 'Lainnya';
}

function getOrCreateAntreanSheet(ss) {
  let sh = ss.getSheetByName(SHEET_ANTRIAN);
  if (!sh) {
    sh = ss.insertSheet(SHEET_ANTRIAN);
    sh.appendRow(ANTRIAN_HEADERS);
    sh.getRange(1, 1, 1, ANTRIAN_HEADERS.length).setFontWeight('bold').setBackground('#0f172a').setFontColor('#38bdf8');
  }
  return sh;
}

function readAntreanPending(ss) {
  const sh = ss.getSheetByName(SHEET_ANTRIAN);
  if (!sh || sh.getLastRow() < 2) return [];
  const vals = sh.getRange(2, 1, sh.getLastRow() - 1, 6).getDisplayValues();
  const list = [];
  for (let i = 0; i < vals.length; i++) {
    const r = vals[i];
    const url = String(r[3] || '').trim();
    const status = String(r[5] || '').trim().toUpperCase();
    if (!url || status === 'SELESAI') continue;
    list.push({
      row: i + 2,
      tanggal: r[0] || '',
      platform: r[1] || detectPlatformFromUrl(url),
      folder: r[2] || SHEET_RISET,
      url: url,
      catatan: r[4] || '',
      status: status || 'MENUNGGU'
    });
  }
  return list;
}

function addAntrean(ss, urlRaw, folderRaw, catatanRaw, platformRaw) {
  const url = String(urlRaw || '').trim();
  if (!url) return { ok: false, error: 'URL kosong' };
  const sh = getOrCreateAntreanSheet(ss);
  const folder = cleanTabName(folderRaw || '') || SHEET_RISET;
  const platform = String(platformRaw || '').trim() || detectPlatformFromUrl(url);
  const catatan = String(catatanRaw || '').trim();

  // Hindari duplikat URL yang masih MENUNGGU
  const pending = readAntreanPending(ss);
  const exists = pending.find(p => p.url === url);
  if (exists) {
    return { ok: true, duplicate: true, folder: exists.folder, platform: exists.platform, count: pending.length };
  }

  sh.appendRow([new Date().toLocaleString('id-ID'), platform, folder, url, catatan, 'MENUNGGU']);
  return { ok: true, duplicate: false, folder: folder, platform: platform, count: pending.length + 1 };
}

function markAntreanDone(ss, rowsOrUrls) {
  const sh = ss.getSheetByName(SHEET_ANTRIAN);
  if (!sh || sh.getLastRow() < 2) return 0;
  const targets = Array.isArray(rowsOrUrls) ? rowsOrUrls : [rowsOrUrls];
  const last = sh.getLastRow();
  const vals = sh.getRange(2, 1, last - 1, 6).getDisplayValues();
  let updated = 0;
  for (let i = 0; i < vals.length; i++) {
    const rowNum = i + 2;
    const url = String(vals[i][3] || '').trim();
    const status = String(vals[i][5] || '').trim().toUpperCase();
    if (status === 'SELESAI') continue;
    const match = targets.some(t => t === 'ALL' || Number(t) === rowNum || String(t || '').trim() === url);
    if (match) {
      sh.getRange(rowNum, 6).setValue('SELESAI');
      updated++;
    }
  }
  return updated;
}

function doGet(e) {
  try {
    const p = (e && e.parameter) || {};
    if (API_KEY && String(p.key || '') !== API_KEY) {
      return jsonOut({ ok: false, error: 'Invalid API key' });
    }
    const ss = SpreadsheetApp.getActiveSpreadsheet();
    const action = String(p.action || '');

    if (action === 'antrean') {
      const items = readAntreanPending(ss);
      return jsonOut({ ok: true, count: items.length, items: items, tabs: daftarTabRiset(ss) });
    }

    if (action === 'done_antrean') {
      const raw = String(p.rows || p.url || 'ALL');
      const targets = raw === 'ALL' ? ['ALL'] : raw.split(',').map(x => x.trim()).filter(Boolean);
      const updated = markAntreanDone(ss, targets);
      return jsonOut({ ok: true, updated: updated, count: readAntreanPending(ss).length });
    }

    if (action === 'add_antrean') {
      const res = addAntrean(ss, p.url, p.folder, p.catatan, p.platform);
      return jsonOut(Object.assign({}, res, { tabs: daftarTabRiset(ss) }));
    }

    if (action === 'archive') {
      const res = arsipkanRiset(p.name || '');
      return jsonOut(Object.assign({}, res, { tabs: daftarTabRiset(ss) }));
    }

    if (action === 'create_folder') {
      const sh = getOrCreateFolderSheet(ss, p.name || '');
      return jsonOut({ ok: true, tab: sh.getName(), tabs: daftarTabRiset(ss) });
    }

    if (action === 'list_all') {
      const tabs = daftarTabRiset(ss);
      const all = tabs.map(name => {
        const sh = ss.getSheetByName(name);
        return { name: name, items: readSheetItems(sh) };
      });
      return jsonOut({ ok: true, tabs: tabs, folders: all });
    }

    const tabs = daftarTabRiset(ss);
    const wanted = cleanTabName(p.tab || SHEET_RISET) || SHEET_RISET;
    const sh = ss.getSheetByName(wanted) || ss.getSheetByName(SHEET_RISET) || (tabs.length ? ss.getSheetByName(tabs[0]) : null);
    if (!sh) return jsonOut({ ok: true, tab: wanted, tabs: tabs, items: [] });

    return jsonOut({ ok: true, tab: sh.getName(), tabs: tabs, items: readSheetItems(sh) });
  } catch (err) {
    return jsonOut({ ok: false, error: String(err) });
  }
}

function doPost(e) {
  try {
    const body = JSON.parse((e.postData && e.postData.contents) || '{}');
    if (API_KEY && body.key !== API_KEY) {
      return jsonOut({ ok: false, error: 'Invalid API key' });
    }
    const ss = SpreadsheetApp.getActiveSpreadsheet();

    if (body.action === 'tambah_antrean') {
      const res = addAntrean(ss, body.url, body.folder, body.catatan || body.notes, body.platform);
      return jsonOut(Object.assign({}, res, { tabs: daftarTabRiset(ss) }));
    }

    if (body.action === 'selesai_antrean') {
      const targets = body.rows || body.urls || (body.url ? [body.url] : ['ALL']);
      const updated = markAntreanDone(ss, targets);
      return jsonOut({ ok: true, updated: updated, count: readAntreanPending(ss).length });
    }

    if (body.action === 'create_folder') {
      const sh = getOrCreateFolderSheet(ss, body.folder || body.name || '');
      return jsonOut({ ok: true, folder: sh.getName(), tabs: daftarTabRiset(ss) });
    }

    const folderName = cleanTabName(body.folder || '') || SHEET_RISET;
    const sh = getOrCreateFolderSheet(ss, folderName);

    const list = Array.isArray(body.items) ? body.items : (body.item ? [body.item] : []);
    if (!list.length) return jsonOut({ ok: false, error: 'Data kosong' });

    const rows = list.map(item => [
      item.tanggal || new Date().toLocaleString('id-ID'),
      item.platform || '',
      item.store || '',
      item.title || '',
      item.price || '',
      item.sold || '',
      item.rating || '',
      item.description || '',
      item.reviews || '',
      item.notes || '',
      item.url || ''
    ]);
    sh.getRange(sh.getLastRow() + 1, 1, rows.length, 11).setValues(rows);

    // Otomatis racik strategi untuk folder mana pun yang baru menerima data!
    try { racikStrategi(sh.getName()); } catch (_) {}

    return jsonOut({ ok: true, folder: sh.getName(), added: rows.length, tabs: daftarTabRiset(ss) });
  } catch (err) {
    return jsonOut({ ok: false, error: String(err) });
  }
}

function racikStrategiTabAktif() {
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  const active = ss.getActiveSheet();
  const name = active ? active.getName() : SHEET_RISET;
  if (name === SHEET_STRATEGI || name.indexOf('STRATEGI - ') === 0) {
    SpreadsheetApp.getUi().alert('Pindah dulu ke tab folder riset (misal RISET atau sandal 883), lalu klik lagi.');
    return;
  }
  racikStrategi(name);
  SpreadsheetApp.getUi().alert('Strategi untuk "' + name + '" selesai diracik!');
}

function racikStrategiSemua() {
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  const tabs = daftarTabRiset(ss);
  let count = 0;
  tabs.forEach(t => {
    try {
      if (racikStrategi(t)) count++;
    } catch (_) {}
  });
  SpreadsheetApp.getUi().alert('Berhasil racik strategi untuk ' + count + ' folder riset!');
}

function racikStrategi(targetTabName) {
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  const srcName = cleanTabName(targetTabName || '') || SHEET_RISET;
  const src = ss.getSheetByName(srcName);
  if (!src) return false;

  const data = src.getDataRange().getValues();
  if (data.length < 2) return false;

  const rows = data.slice(1).filter(r => String(r[3] || '').trim() !== '');
  if (!rows.length) return false;

  const prices = [];
  const wordCount = {};
  const stopWords = new Set(['dan','yang','di','ke','dari','untuk','ini','itu','dengan','nya','rp','size','warna','model']);

  const painRules = [
    { key: 'ukuran', label: 'Ukuran / Kekecilan / Kebesaran', words: ['kecil','kekecilan','kekcilan','besar','sempit','sesak','ukuran','size','insole','sol'], angle: 'Slide foto ke-2 wajib tabel INSOLE DALAM (cm) + foto penggaris di dalam sandal.', count: 0 },
    { key: 'licin', label: 'Licin / Kurang Anti-Slip', words: ['licin','slip','kepleset','jatuh'], angle: 'Hook 3 detik: tes gesek sol bergerigi di lantai keramik basah.', count: 0 },
    { key: 'lepas', label: 'Charm / Tali Gampang Lepas', words: ['lepas','copot','putus','patah','rusak'], angle: 'Close-up tangan tarik ringan charm & strap belakang buat buktiin kuat.', count: 0 },
    { key: 'keras', label: 'Keras / Kaku / Bikin Lecet', words: ['keras','kaku','sakit','lecet','tipis'], angle: 'Mulai video dengan bend test (tekuk sandal sampai melengkung).', count: 0 },
    { key: 'bau', label: 'Bau Karet Menyengat', words: ['bau','menyengat'], angle: 'Tekankan bahan EVA bersih & nyaman tanpa bau menyengat.', count: 0 }
  ];

  rows.forEach(r => {
    const title = String(r[3] || '');
    const priceRaw = String(r[4] || '').split('-')[0].replace(/[.,]00\b/, '').replace(/[^\d]/g, '');
    const pNum = Number(priceRaw);
    if (pNum > 1000 && pNum < 5000000) prices.push(pNum);

    const seen = new Set();
    title.toLowerCase().replace(/[^a-z0-9\s]/g, ' ').split(/\s+/).forEach(w => {
      if (w.length >= 3 && !stopWords.has(w) && !/^\d+$/.test(w) && !seen.has(w)) {
        seen.add(w);
        wordCount[w] = (wordCount[w] || 0) + 1;
      }
    });

    const revText = (String(r[7] || '') + ' ' + String(r[8] || '')).toLowerCase();
    painRules.forEach(rule => {
      if (rule.words.some(w => revText.includes(w))) rule.count++;
    });
  });

  prices.sort((a, b) => a - b);
  const minP = prices.length ? 'Rp ' + prices[0].toLocaleString('id-ID') : '-';
  const maxP = prices.length ? 'Rp ' + prices[prices.length - 1].toLocaleString('id-ID') : '-';
  const avgP = prices.length ? 'Rp ' + Math.round(prices.reduce((a, b) => a + b, 0) / prices.length).toLocaleString('id-ID') : '-';

  const topWords = Object.entries(wordCount).sort((a, b) => b[1] - a[1]).slice(0, 12);
  painRules.sort((a, b) => b.count - a.count);
  const topPain = painRules[0];
  const draftTitle = topWords.slice(0, 8).map(x => x[0].charAt(0).toUpperCase() + x[0].slice(1)).join(' ');
  const draftDesc = draftTitle + '\n\n' +
    'Keunggulan Produk:\n' +
    '• Bahan EVA empuk, ringan & lentur nyaman dipakai harian.\n' +
    '• ' + topPain.angle + '\n\n' +
    'PANDUAN UKURAN INSOLE DALAM (CM) — BUKAN SOL LUAR:\n' +
    '(Isi ukuran cm sesuai stok kamu di sini)\n\n' +
    'Tips: Ukur telapak kaki dari tumit sampai ujung jari + 0,5 sampai 1 cm.';

  const outName = srcName === SHEET_RISET ? SHEET_STRATEGI : ('STRATEGI - ' + srcName);
  let out = ss.getSheetByName(outName);
  if (!out) out = ss.insertSheet(outName);
  out.clear();

  const lines = [
    ['RINGKASAN PASAR (OTOMATIS)', 'NILAI', 'CATATAN'],
    ['Total Produk Diriset', rows.length, 'Dari tab ' + srcName],
    ['Harga Termurah', minP, 'Batas bawah kompetitor'],
    ['Harga Tertinggi', maxP, 'Batas atas kompetitor'],
    ['Rata-rata Harga Pasar', avgP, 'Patokan ideal harga jual'],
    ['', '', ''],
    ['KELUHAN KOMPETITOR TERBANYAK', 'JUMLAH PRODUK', 'ANGLE JUALAN / SOLUSI'],
    ...painRules.map(p => [p.label, p.count, p.angle]),
    ['', '', ''],
    ['TOP KATA KUNCI JUDUL', 'FREKUENSI', ''],
    ...topWords.map(w => [w[0], w[1], '']),
    ['', '', ''],
    ['REKOMENDASI SIAP PAKAI', 'ISI', ''],
    ['Draf Judul SEO', draftTitle, 'Gabungan kata kunci teratas (tanpa duplikat)'],
    ['Hook 3 Detik Video', topPain.count > 0 ? 'Sering kecewa soal ' + topPain.label.toLowerCase() + '? Cek ini dulu!' : 'Jangan beli sebelum cek tekukan & sol bawahnya!', 'Menyerang keluhan #1'],
    ['Draf Deskripsi Anti-Retur', draftDesc, 'Siap tempel & lengkapi cm']
  ];

  const rowKwHeader = 14;
  const rowRecHeader = 14 + topWords.length + 2;

  out.getRange(1, 1, lines.length, 3).setValues(lines);
  out.getRange(1, 1, 1, 3).setFontWeight('bold').setBackground('#0f172a').setFontColor('#10b981');
  out.getRange(7, 1, 1, 3).setFontWeight('bold').setBackground('#0f172a').setFontColor('#38bdf8');
  out.getRange(rowKwHeader, 1, 1, 3).setFontWeight('bold').setBackground('#0f172a').setFontColor('#a78bfa');
  out.getRange(rowRecHeader, 1, 1, 3).setFontWeight('bold').setBackground('#0f172a').setFontColor('#fbbf24');
  out.getRange(lines.length, 2).setWrap(true);
  out.autoResizeColumns(1, 3);
  return true;
}

function jsonOut(obj) {
  return ContentService
    .createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}
