package tr.namaz.hatirlatici;

/** Türkiye'nin 81 ili (il merkezi koordinatları). */
public final class Cities {
    private Cities() {}

    public static final String[] NAMES = {
            "Adana", "Adıyaman", "Afyonkarahisar", "Ağrı", "Aksaray", "Amasya", "Ankara", "Antalya",
            "Ardahan", "Artvin", "Aydın", "Balıkesir", "Bartın", "Batman", "Bayburt", "Bilecik",
            "Bingöl", "Bitlis", "Bolu", "Burdur", "Bursa", "Çanakkale", "Çankırı", "Çorum",
            "Denizli", "Diyarbakır", "Düzce", "Edirne", "Elazığ", "Erzincan", "Erzurum", "Eskişehir",
            "Gaziantep", "Giresun", "Gümüşhane", "Hakkari", "Hatay", "Iğdır", "Isparta", "İstanbul",
            "İzmir", "Kahramanmaraş", "Karabük", "Karaman", "Kars", "Kastamonu", "Kayseri", "Kilis",
            "Kırıkkale", "Kırklareli", "Kırşehir", "Kocaeli", "Konya", "Kütahya", "Malatya", "Manisa",
            "Mardin", "Mersin", "Muğla", "Muş", "Nevşehir", "Niğde", "Ordu", "Osmaniye",
            "Rize", "Sakarya", "Samsun", "Siirt", "Sinop", "Sivas", "Şanlıurfa", "Şırnak",
            "Tekirdağ", "Tokat", "Trabzon", "Tunceli", "Uşak", "Van", "Yalova", "Yozgat", "Zonguldak"
    };

    /** {enlem, boylam} — NAMES ile aynı sırada. */
    public static final double[][] COORDS = {
            {37.000, 35.321}, {37.764, 38.276}, {38.757, 30.539}, {39.720, 43.051}, {38.369, 34.030},
            {40.650, 35.835}, {39.925, 32.837}, {36.897, 30.713}, {41.110, 42.702}, {41.183, 41.818},
            {37.845, 27.840}, {39.648, 27.882}, {41.634, 32.338}, {37.887, 41.132}, {40.255, 40.225},
            {40.142, 29.979}, {38.885, 40.498}, {38.401, 42.108}, {40.735, 31.608}, {37.720, 30.290},
            {40.183, 29.067}, {40.155, 26.414}, {40.601, 33.614}, {40.550, 34.955}, {37.783, 29.094},
            {37.914, 40.230}, {40.844, 31.157}, {41.677, 26.556}, {38.674, 39.222}, {39.750, 39.500},
            {39.904, 41.268}, {39.776, 30.520}, {37.066, 37.383}, {40.913, 38.390}, {40.460, 39.481},
            {37.574, 43.741}, {36.202, 36.160}, {39.920, 44.045}, {37.764, 30.556}, {41.010, 28.976},
            {38.419, 27.129}, {37.585, 36.937}, {41.204, 32.627}, {37.181, 33.215}, {40.608, 43.097},
            {41.389, 33.783}, {38.721, 35.487}, {36.718, 37.121}, {39.846, 33.515}, {41.735, 27.225},
            {39.146, 34.161}, {40.765, 29.940}, {37.871, 32.485}, {39.420, 29.983}, {38.355, 38.309},
            {38.612, 27.426}, {37.312, 40.735}, {36.812, 34.641}, {37.215, 28.364}, {38.743, 41.506},
            {38.625, 34.712}, {37.966, 34.679}, {40.984, 37.876}, {37.074, 36.247}, {41.025, 40.518},
            {40.776, 30.403}, {41.287, 36.330}, {37.933, 41.943}, {42.027, 35.151}, {39.748, 37.017},
            {37.167, 38.794}, {37.518, 42.454}, {40.978, 27.511}, {40.313, 36.554}, {41.003, 39.717},
            {39.108, 39.548}, {38.682, 29.408}, {38.494, 43.380}, {40.655, 29.276}, {39.820, 34.808},
            {41.456, 31.799}
    };

    public static int indexOf(String name) {
        for (int i = 0; i < NAMES.length; i++) if (NAMES[i].equals(name)) return i;
        return -1;
    }
}
