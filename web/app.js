const subeFiltre = document.getElementById("subeFiltre");
const urunSube = document.getElementById("urunSube");
const urunKategori = document.getElementById("urunKategori");
const garantiAlani = document.getElementById("garantiAlani");
const sktAlani = document.getElementById("sktAlani");
const urunForm = document.getElementById("urunForm");
const urunTabloBody = document.getElementById("urunTabloBody");
const satisTabloBody = document.getElementById("satisTabloBody");
const yenileBtn = document.getElementById("yenileBtn");

urunKategori.addEventListener("change", () => {
  const isElektronik = urunKategori.value === "ELEKTRONIK";
  garantiAlani.classList.toggle("hidden", !isElektronik);
  sktAlani.classList.toggle("hidden", isElektronik);
});

subeFiltre.addEventListener("change", () => urunleriYukle());
yenileBtn.addEventListener("click", () => tumunuYukle());

urunForm.addEventListener("submit", async (e) => {
  e.preventDefault();
  const payload = {
    subeId: Number(urunSube.value),
    kategori: urunKategori.value,
    ad: document.getElementById("urunAd").value.trim(),
    birimFiyat: Number(document.getElementById("urunFiyat").value),
    stokAdedi: Number(document.getElementById("urunStok").value),
    garantiAy: Number(document.getElementById("urunGaranti").value),
    sonKullanmaTarihi: document.getElementById("urunSkt").value
  };

  const res = await fetch("/api/urunler", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload)
  });
  const data = await res.json();
  if (!res.ok) {
    bildirimGoster(data.error || "Ürün eklenemedi", "error");
    return;
  }
  urunForm.reset();
  urunKategori.dispatchEvent(new Event("change"));
  bildirimGoster("Ürün başarıyla eklendi", "success");
  tumunuYukle();
});

async function subeleriYukle() {
  const res = await fetch("/api/subeler");
  const subeler = await res.json();
  const seciliFiltre = subeFiltre.value;

  subeFiltre.innerHTML = `<option value="all">Tüm Şubeler</option>`;
  urunSube.innerHTML = "";

  subeler.forEach((s) => {
    const opt1 = document.createElement("option");
    opt1.value = s.id;
    opt1.textContent = `${s.subeAdi} (${s.sehir})`;
    subeFiltre.appendChild(opt1);

    const opt2 = document.createElement("option");
    opt2.value = s.id;
    opt2.textContent = `${s.subeAdi} (${s.sehir})`;
    urunSube.appendChild(opt2);
  });

  if (seciliFiltre) subeFiltre.value = seciliFiltre;
}

async function urunleriYukle() {
  const subeId = subeFiltre.value;
  const res = await fetch(`/api/urunler?subeId=${encodeURIComponent(subeId)}`);
  const urunler = await res.json();

  let toplamStok = 0;
  urunTabloBody.innerHTML = "";

  if (urunler.length === 0) {
    urunTabloBody.innerHTML = `<tr><td colspan="7" style="color:#94a3b8">Bu filtre için kayıtlı ürün bulunmuyor.</td></tr>`;
  } else {
    urunler.forEach((u) => {
      toplamStok += u.stokAdedi;
      const rozetClass = u.kategori === "ELEKTRONIK" ? "badge-elektronik" : "badge-gida";
      const tr = document.createElement("tr");
      tr.innerHTML = `
        <td><strong>${escapeHtml(u.ad)}</strong></td>
        <td>${escapeHtml(u.subeAdi)}</td>
        <td><span class="badge ${rozetClass}">${u.kategori}</span></td>
        <td>${escapeHtml(u.ozetBilgi)}</td>
        <td>${Number(u.birimFiyat).toFixed(2)} ₺</td>
        <td><strong>${u.stokAdedi}</strong></td>
        <td>
          <div class="sell-controls">
            <input type="number" min="1" max="${Math.max(1, u.stokAdedi)}" value="1" class="sell-qty" id="adet-${u.id}" />
            <button class="btn btn-sell" onclick="satisYap(${u.id})">Sat</button>
            <button class="btn btn-del" onclick="urunSil(${u.id})">Sil</button>
          </div>
        </td>
      `;
      urunTabloBody.appendChild(tr);
    });
  }

  document.getElementById("statUrunSayisi").textContent = urunler.length;
  document.getElementById("statStokAdedi").textContent = toplamStok;
}

async function satisYap(urunId) {
  const adetInput = document.getElementById(`adet-${urunId}`);
  const adet = Number(adetInput.value);
  const res = await fetch("/api/satis", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ urunId, adet })
  });
  const data = await res.json();
  if (!res.ok) {
    bildirimGoster(data.error || "Satış başarısız", "error");
    return;
  }
  bildirimGoster(`Satış alındı! OOP Tutar: ${Number(data.toplamTutar).toFixed(2)} ₺ (Kalan stok: ${data.yeniStok})`, "success");
  tumunuYukle();
}

async function urunSil(id) {
  const res = await fetch(`/api/urunler?id=${id}`, { method: "DELETE" });
  if (res.ok) {
    bildirimGoster("Ürün silindi", "success");
    tumunuYukle();
  }
}

async function satislarYukle() {
  const res = await fetch("/api/satislar");
  const satislar = await res.json();
  satisTabloBody.innerHTML = "";
  let toplamCiro = 0;

  if (satislar.length === 0) {
    satisTabloBody.innerHTML = `<tr><td colspan="6" style="color:#94a3b8">Henüz satış kaydı yok.</td></tr>`;
  } else {
    satislar.forEach((s) => {
      toplamCiro += Number(s.toplamTutar);
      const tr = document.createElement("tr");
      tr.innerHTML = `
        <td>#${s.id}</td>
        <td>${escapeHtml(s.urunAdi)}</td>
        <td>${escapeHtml(s.subeAdi)}</td>
        <td>${s.adet}</td>
        <td><strong>${Number(s.toplamTutar).toFixed(2)} ₺</strong></td>
        <td>${escapeHtml(s.tarih)}</td>
      `;
      satisTabloBody.appendChild(tr);
    });
  }

  document.getElementById("statCiro").textContent = `${toplamCiro.toFixed(2)} ₺`;
}

function bildirimGoster(mesaj, tip = "success") {
  const toast = document.getElementById("toast");
  toast.textContent = mesaj;
  toast.className = `toast ${tip}`;
  clearTimeout(window._toastTimer);
  window._toastTimer = setTimeout(() => {
    toast.className = "toast hidden";
  }, 3200);
}

function escapeHtml(str) {
  return String(str)
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll("\"", "&quot;");
}

async function tumunuYukle() {
  await subeleriYukle();
  await urunleriYukle();
  await satislarYukle();
}

tumunuYukle();