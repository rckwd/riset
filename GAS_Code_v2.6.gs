/**
 * SRF Riset Kompetitor -> Auto-Racik Strategi + Arsip per Produk + Endpoint GET untuk APK (v2.6)
 * Kompatibel penuh dengan Ekstensi Chrome v2.4 (doPost) dan APK SRF Riset Studio v1.1 (doGet).
 */

const SHEET_RISET = 'RISET';
const SHEET_STRATEGI = 'STRATEGI';
const API_KEY = ''; // kosongkan '' = tanpa kunci, atau isi misal 'SRF'

function onOpen() {
  SpreadsheetApp.getUi()
    .createMenu('SRF Riset')
    .addItem('⚡ Racik Strategi Otomatis', 'racikStrategi')
    .addItem('📦 Arsipkan Riset → Mulai Baru', 'arsipkanPrompt')
    .addToUi();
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
  const cleanName = String(namaProduk || '').trim() || ('Sesi ' + Utilities.formatDate(new Date(), ss.getSpreadsheetTimeZone(), 'dd-MM HH.mm'));
  let targetName = 'ARSIP - ' + cleanName;
  let suffix = 2;
  while (ss.getSheetByName(targetName)) {
    targetName = 'ARSIP - ' + cleanName + ' (' + suffix + ')';
    suffix++;
  }
  const copy = src.copyTo(ss);
  copy.setName(targetName);

  // Bersihkan baris data tab RISET (header baris 1 tetap utuh)
  if (src.getLastRow() > 1) {
    src.deleteRows(2, src.getLastRow() - 1);
  }
  const strat = ss.getSheetByName(SHEET_STRATEGI);
  if (strat) strat.clear();

  return { ok: true, tab: targetName };
}

function daftarTabRiset(ss) {
  return ss.getSheets()
    .map(s => s.getName())
    .filter(n => n === SHEET_RISET || n.indexOf('ARSIP - ') === 0);
}

function doGet(e) {
  try {
    const p = (e && e.parameter) || {};
    if (API_KEY && String(p.key || '') !== API_KEY) {
      return jsonOut({ ok: false, error: 'Invalid API key' });
    }
    const ss = SpreadsheetApp.getActiveSpreadsheet();

    // Opsional: arsipkan langsung dari APK
    if (String(p.action || '') === 'archive') {
      const res = arsipkanRiset(p.name || '');
      return jsonOut(Object.assign({}, res, { tabs: daftarTabRiset(ss) }));
    }

    const tabs = daftarTabRiset(ss);
    const wanted = String(p.tab || SHEET_RISET).trim();
    const sh = ss.getSheetByName(wanted) || ss.getSheetByName(SHEET_RISET);
    if (!sh) return jsonOut({ ok: true, tab: wanted, tabs: tabs, items: [] });

    const last = sh.getLastRow();
    const items = [];
    if (last >= 2) {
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
    }
    return jsonOut({ ok: true, tab: sh.getName(), tabs: tabs, items: items });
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
    let sh = ss.getSheetByName(SHEET_RISET);
    if (!sh) {
      sh = ss.insertSheet(SHEET_RISET);
      sh.appendRow([
        'Tanggal', 'Platform', 'Toko', 'Judul Produk',
        'Harga', 'Terjual / Penilaian', 'Rating',
        'Deskripsi Produk', 'Ulasan Produk', 'Angle / Catatan', 'URL'
      ]);
      sh.getRange(1, 1, 1, 11).setFontWeight('bold');
    }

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

    try { racikStrategi(); } catch (_) {}
    return jsonOut({ ok: true, added: rows.length });
  } catch (err) {
    return jsonOut({ ok: false, error: String(err) });
  }
}

function racikStrategi() {
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  const src = ss.getSheetByName(SHEET_RISET);
  if (!src) return;

  const data = src.getDataRange().getValues();
  if (data.length < 2) return;

  const rows = data.slice(1).filter(r => String(r[3] || '').trim() !== '');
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
    const priceRaw = String(r[4] || '').replace(/[.,]00\b/, '').replace(/[^\d]/g, '');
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
    'Tips: Ukur telapak kaki anak dari tumit sampai ujung jari + 0,5 sampai 1 cm.';

  let out = ss.getSheetByName(SHEET_STRATEGI);
  if (!out) out = ss.insertSheet(SHEET_STRATEGI);
  out.clear();

  const lines = [
    ['RINGKASAN PASAR (OTOMATIS)', 'NILAI', 'CATATAN'],
    ['Total Produk Diriset', rows.length, 'Dari tab ' + SHEET_RISET],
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

  out.getRange(1, 1, lines.length, 3).setValues(lines);
  out.getRange(1, 1, 1, 3).setFontWeight('bold').setBackground('#0f172a').setFontColor('#10b981');
  out.getRange(7, 1, 1, 3).setFontWeight('bold').setBackground('#0f172a').setFontColor('#38bdf8');
  out.getRange(14, 1, 1, 3).setFontWeight('bold').setBackground('#0f172a').setFontColor('#fbbf24');
  out.getRange(lines.length, 2).setWrap(true);
  out.autoResizeColumns(1, 3);
}

function jsonOut(obj) {
  return ContentService
    .createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}
