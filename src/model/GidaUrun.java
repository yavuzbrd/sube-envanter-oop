package model;

public class GidaUrun extends Urun {
    private String sonKullanmaTarihi;

    public GidaUrun(int id, int subeId, String ad, double birimFiyat, int stokAdedi, String sonKullanmaTarihi) {
        super(id, subeId, ad, "GIDA", birimFiyat, stokAdedi);
        this.sonKullanmaTarihi = sonKullanmaTarihi;
    }

    @Override
    public double hesaplaSatisTutari(int adet) {
        double araToplam = getBirimFiyat() * adet * 1.01;
        if (adet >= 5) {
            araToplam = araToplam * 0.90;
        }
        return araToplam;
    }

    @Override
    public String ozetBilgi() {
        return "SKT: " + sonKullanmaTarihi + " (%1 KDV)";
    }

    public String getSonKullanmaTarihi() { return sonKullanmaTarihi; }
}