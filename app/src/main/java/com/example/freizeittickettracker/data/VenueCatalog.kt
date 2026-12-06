package com.example.freizeittickettracker.data

object VenueCatalog {
    val venues: List<Venue> = listOf(
        // ==========================================
        // 1. BERGBAHNEN & SKIGEBIETE (SKI)
        // ==========================================
        Venue("ski_nordkette", "Innsbrucker Nordkettenbahnen", VenueCategory.SKI, 47.2865, 11.3989, 48.0, 1200, "Innsbruck Hafelekar & Seegrube"),
        Venue("ski_patscherkofel", "Patscherkofelbahn Igls", VenueCategory.SKI, 47.2272, 11.4132, 45.0, 1000, "Innsbrucker Hausberg"),
        Venue("ski_muttereralm", "Muttereralm Götzens/Mutters", VenueCategory.SKI, 47.2268, 11.3725, 42.5, 900, "Familien-Skigebiet"),
        Venue("ski_axamer_lizum", "Axamer Lizum", VenueCategory.SKI, 47.1958, 11.3025, 54.0, 1500, "Das weiße Dachl"),
        Venue("ski_kuehtai", "Kühtai Bergbahnen", VenueCategory.SKI, 47.2140, 11.0205, 52.0, 1200, "Höchstgelegener Wintersportort"),
        Venue("ski_rangger_koepfl", "Oberperfuss Rangger Köpfl", VenueCategory.SKI, 47.2618, 11.2394, 38.0, 800, "Nachtski & Familienabfahrt"),
        Venue("ski_glungezer", "Glungezerbahn Tulfes", VenueCategory.SKI, 47.2642, 11.5325, 43.0, 900, "Panoramaskigebiet & Tulfein"),
        Venue("ski_seefeld_rosshuette", "Rosshütte Seefeld", VenueCategory.SKI, 47.3326, 11.1965, 56.5, 1100, "Olympiaregion Seefeld"),
        Venue("ski_schlick2000", "Schlick 2000 Fulpmes", VenueCategory.SKI, 47.1538, 11.3482, 53.0, 1200, "Stubaital Skizentrum"),
        Venue("ski_stubai_glacier", "Stubaier Gletscher", VenueCategory.SKI, 47.0105, 11.1578, 67.0, 2000, "Königreich des Schnees"),
        Venue("ski_serles", "Serlesbahnen Mieders", VenueCategory.SKI, 47.1385, 11.3855, 38.0, 800, "Erlebnisberg Serles"),
        Venue("ski_elfer", "Elferbahnen Neustift", VenueCategory.SKI, 47.1082, 11.3072, 39.0, 800, "Pinnistal & Elfer"),
        Venue("ski_bergeralm", "Bergeralm Steinach", VenueCategory.SKI, 47.0867, 11.4674, 48.0, 1000, "Wipptal Ski- & Rodelarena"),
        Venue("ski_ischgl", "Silvretta Arena Ischgl / Samnaun", VenueCategory.SKI, 47.0118, 10.2912, 76.0, 2000, "Paznaun Skiarena"),
        Venue("ski_arlberg_stanton", "Ski Arlberg (St. Anton)", VenueCategory.SKI, 47.1296, 10.2685, 78.0, 2500, "Wiege des alpinen Skilaufs"),
        Venue("ski_arlberg_lech", "Ski Arlberg (Lech / Zürs / Warth)", VenueCategory.SKI, 47.2104, 10.1425, 78.0, 2500, "Arlberg West"),
        Venue("ski_gurgl", "Obergurgl - Hochgurgl", VenueCategory.SKI, 46.8712, 11.0265, 71.0, 1800, "Diamant der Alpen"),
        Venue("ski_galtuer", "Silvapark Galtür", VenueCategory.SKI, 46.9685, 10.1875, 57.0, 1200, "Erlebnisskigebiet"),
        Venue("ski_kappl", "Bergbahnen Kappl", VenueCategory.SKI, 47.0612, 10.3725, 55.0, 1200, "Dias Alpe"),
        Venue("ski_kellerjoch", "Kellerjochbahn Schwaz", VenueCategory.SKI, 47.3411, 11.6668, 39.0, 800, "Silberregion Karwendel"),
        Venue("ski_koessen", "Hochkössen (Unterberg)", VenueCategory.SKI, 47.6612, 12.4085, 48.5, 1100, "Kaiserwinkl Bergbahnen"),
        Venue("ski_katzenkopf", "Katzenkopf Leutasch", VenueCategory.SKI, 47.3780, 11.1650, 36.0, 500, "Familienskigebiet Leutasch"),
        Venue("ski_seefeld_birkenlift", "Birkenlift Seefeld", VenueCategory.SKI, 47.3290, 11.1910, 25.0, 300, "Übungslift im Ort"),
        Venue("ski_geigenbuehel", "Skilift Geigenbühel", VenueCategory.SKI, 47.3310, 11.1680, 25.0, 400, "Seefeld / Wildmoos"),
        Venue("ski_kolsassberg", "Skilift Kolsassberg", VenueCategory.SKI, 47.2720, 11.6450, 25.0, 400, "Dorflift"),
        Venue("ski_kinderland_rinn", "Kinderland Rinn", VenueCategory.SKI, 47.2490, 11.5030, 25.0, 400, "Kinderskigebiet"),
        Venue("ski_trins", "Skilift Trins", VenueCategory.SKI, 47.0830, 11.4200, 25.0, 400, "Gschnitztal"),
        Venue("ski_milders", "Sonnenbahn Milders", VenueCategory.SKI, 47.1050, 11.3110, 25.0, 400, "Neustift im Stubaital"),
        Venue("ski_gries_sellrain", "Sonnenberglift Gries im Sellrain", VenueCategory.SKI, 47.1960, 11.1540, 25.0, 400, "Sellraintal"),
        Venue("ski_stans_burglift", "Burglift Stans", VenueCategory.SKI, 47.3640, 11.7110, 25.0, 400, "Dorflift Stans"),
        Venue("ski_voegelsberg", "Vögelsberg Wattens", VenueCategory.SKI, 47.2810, 11.5900, 25.0, 500, "Wattenberg"),
        Venue("ski_weerberg", "Hüttegglift Weerberg", VenueCategory.SKI, 47.2900, 11.6650, 25.0, 400, "Dorflift"),
        Venue("ski_wattenberg", "Wildstättlift Wattenberg", VenueCategory.SKI, 47.2670, 11.6150, 25.0, 400, "Dorflift"),

        // ==========================================
        // 2. RODELBAHNEN (SLED)
        // ==========================================
        Venue("rodel_elfer", "Elferbahnen Rodelarena Neustift", VenueCategory.SLED, 47.1082, 11.3072, 34.0, 800, "2x 8 km beschneit & beleuchtet"),
        Venue("rodel_serles", "Serlesbahnen Rodelbahn Mieders", VenueCategory.SLED, 47.1385, 11.3855, 29.0, 800, "Nachtrodeln & Tag"),
        Venue("rodel_bergeralm", "Bergeralm Rodelarena Steinach", VenueCategory.SLED, 47.0867, 11.4674, 32.0, 900, "Beleuchtete Rodelbahn"),
        Venue("rodel_rangger", "Rangger Köpfl Naturrodelbahn", VenueCategory.SLED, 47.2618, 11.2394, 26.0, 800, "10 km Rodelabfahrt"),
        Venue("rodel_glungezer", "Glungezer Panoramarodelbahn", VenueCategory.SLED, 47.2642, 11.5325, 30.0, 800, "Panoramabahn bis Mittelstation"),
        Venue("rodel_kellerjoch", "Kellerjoch Rodelbahn Grafenast", VenueCategory.SLED, 47.3411, 11.6668, 25.0, 700, "Längste Rodelbahn Schwaz"),
        Venue("rodel_kappl", "Bergbahnen Kappl Rodelbahn", VenueCategory.SLED, 47.0612, 10.3725, 28.0, 800, "Paznaun"),
        Venue("rodel_kuehtai", "Kühtai Rodelbahn", VenueCategory.SLED, 47.2140, 11.0205, 25.0, 800, "Rodeln im Kühtai"),
        Venue("rodel_gurgl", "Gurgl Rodelbahn", VenueCategory.SLED, 46.8712, 11.0265, 25.0, 1000, "Skiregion Gurgl"),
        Venue("rodel_katzenkopf", "Katzenkopf Rodelbahn Leutasch", VenueCategory.SLED, 47.3780, 11.1650, 20.0, 500, "Leutasch"),
        Venue("rodel_schlick", "Schlick 2000 Rodelbahn", VenueCategory.SLED, 47.1538, 11.3482, 28.0, 1000, "Stubaital"),

        // ==========================================
        // 3. EISLAUFEN & EISSPORT (ICE)
        // ==========================================
        Venue("ice_olympiaworld", "Olympiaworld Innsbruck (Eishalle & Außenring)", VenueCategory.ICE, 47.2575, 11.4101, 7.5, 400, "Große Eislauf-Arena"),
        Venue("ice_goetzens", "Eissportzentrum Götzens", VenueCategory.ICE, 47.2351, 11.3121, 6.5, 350, "Kunsteisbahn & Publikumslauf"),
        Venue("ice_wattens", "Kunsteislaufplatz Wattens", VenueCategory.ICE, 47.2882, 11.5912, 5.5, 300, "Freiluft-Kunsteisbahn"),
        Venue("ice_steinach", "Eishalle Steinach", VenueCategory.ICE, 47.0960, 11.4640, 6.0, 300, "Wipptal"),
        Venue("ice_baggersee", "Eislaufplatz Baggersee Innsbruck", VenueCategory.ICE, 47.2620, 11.4380, 6.0, 300, "Natureis am Baggersee"),
        Venue("ice_hoetting_west", "Eislaufplatz Hötting-West", VenueCategory.ICE, 47.2700, 11.3570, 6.0, 300, "Innsbruck West"),
        Venue("ice_igls", "Eislaufplatz Igls", VenueCategory.ICE, 47.2310, 11.4110, 6.0, 300, "Innsbruck-Igls"),
        Venue("ice_schwaz", "Eislaufplatz Schwaz", VenueCategory.ICE, 47.3450, 11.7050, 6.0, 300, "Silberstadt"),
        Venue("ice_silz", "Eislaufplatz Silz", VenueCategory.ICE, 47.2670, 10.9300, 6.0, 300, "Oberinntal"),
        Venue("ice_trins", "Eislaufplatz Trins", VenueCategory.ICE, 47.0820, 11.4140, 6.0, 300, "Gschnitztal"),
        Venue("ice_vomp", "Eislaufplatz Vomp", VenueCategory.ICE, 47.3480, 11.6850, 6.0, 300, "Vomp"),
        Venue("ice_zirl", "Eislaufplatz Zirl", VenueCategory.ICE, 47.2740, 11.2400, 6.0, 300, "Zirl"),

        // ==========================================
        // 4. BÄDER & BADESEEN (POOL)
        // ==========================================
        Venue("pool_tivoli_hallenbad", "Hallenbad Amraser Straße (Innsbruck)", VenueCategory.POOL, 47.2622, 11.4082, 8.0, 400, "IKB Hallenbad"),
        Venue("pool_olympisches_dorf", "Hallenbad O-Dorf Innsbruck", VenueCategory.POOL, 47.2721, 11.4468, 10.5, 500, "Sauna & Hallenbad"),
        Venue("pool_hoettinger_au", "Hallenbad Höttinger Au Innsbruck", VenueCategory.POOL, 47.2648, 11.3789, 8.0, 400, "Sportbecken 50m"),
        Venue("pool_telfer_bad", "Telfer Bad (Hallenbad & Freibad)", VenueCategory.POOL, 47.3051, 11.0715, 12.5, 500, "Allwetterbad Telfs"),
        Venue("pool_hall_in_tirol", "Schwimmbad Hall (Hallenbad)", VenueCategory.POOL, 47.2831, 11.5122, 8.5, 400, "Hallenbad"),
        Venue("pool_tivoli_freibad", "Tivoli Freibad Innsbruck", VenueCategory.POOL, 47.2585, 11.4112, 7.2, 500, "Freibad"),
        Venue("lake_baggersee_rossau", "Baggersee Rossau Innsbruck", VenueCategory.POOL, 47.2691, 11.4585, 6.5, 600, "Badesee"),
        Venue("lake_natters", "Natterer See", VenueCategory.POOL, 47.2341, 11.3412, 7.0, 500, "Naturbadesee mit Riesenrutsche"),
        Venue("pool_hall_freibad", "Schwimmbad Hall (Freibad)", VenueCategory.POOL, 47.2805, 11.5075, 7.0, 450, "Freibad"),
        Venue("pool_wattens_freibad", "Alpenbad Wattens", VenueCategory.POOL, 47.2891, 11.5932, 7.0, 450, "Erlebnisfreibad"),
        Venue("pool_schwaz_freibad", "Erlebnisfreibad Schwaz", VenueCategory.POOL, 47.3465, 11.7051, 6.5, 450, "Erlebnisfreibad"),
        Venue("lake_weissensee_tirol", "Badesee Weißlahn Terfens", VenueCategory.POOL, 47.3235, 11.6421, 6.0, 500, "Freizeitzentrum"),
        Venue("pool_zirl_freibad", "Schwimmbad Zirl", VenueCategory.POOL, 47.2715, 11.2425, 6.5, 450, "Freibad"),
        Venue("pool_mutters", "Familienbad Mutters", VenueCategory.POOL, 47.2300, 11.3800, 6.0, 300, "Freibad"),
        Venue("pool_steinach", "Freischwimmbad Steinach", VenueCategory.POOL, 47.0920, 11.4620, 6.0, 300, "Freibad Wipptal"),
        Venue("pool_voels", "Völser Badl", VenueCategory.POOL, 47.2600, 11.3300, 6.0, 300, "Freibad Völs"),
        Venue("pool_inzing", "Schwimmbad Inzing", VenueCategory.POOL, 47.2720, 11.2050, 6.0, 300, "Freibad"),
        Venue("pool_mieders", "Schwimmbad Mieders", VenueCategory.POOL, 47.1380, 11.3840, 6.0, 300, "Freibad Stubaital"),
        Venue("pool_strandperle", "Strandperle Seefeld", VenueCategory.POOL, 47.3220, 11.1850, 6.0, 300, "Wildsee Seefeld"),

        // ==========================================
        // 5. KULTUR & SEHENSWÜRDIGKEITEN (CULTURE)
        // ==========================================
        Venue("cult_swarovski", "Swarovski Kristallwelten Wattens", VenueCategory.CULTURE, 47.2941, 11.6008, 25.0, 500, "Wunderkammern & Garten"),
        Venue("cult_zeughaus", "Museum im Zeughaus Innsbruck", VenueCategory.CULTURE, 47.2701, 11.4085, 8.5, 300, "Maximilianisches Zeughaus"),
        Venue("cult_volkskunstmuseum", "Tiroler Volkskunstmuseum & Hofkirche", VenueCategory.CULTURE, 47.2685, 11.3955, 13.0, 300, "Schwarze Mander & Stuben"),
        Venue("cult_tirol_panorama", "Das Tirol Panorama mit Kaiserjägermuseum", VenueCategory.CULTURE, 47.2505, 11.4012, 13.0, 350, "Riesenrundgemälde am Bergisel"),
        Venue("cult_muenze_hall", "Burg Hasegg / Münze Hall", VenueCategory.CULTURE, 47.2795, 11.5065, 12.5, 300, "Wiege des Talers"),
        Venue("cult_audioversum", "Audioversum Innsbruck", VenueCategory.CULTURE, 47.2640, 11.3970, 10.0, 200, "Science Center rund ums Hören"),
        Venue("cult_grassmayr", "Glockenmuseum Grassmayr", VenueCategory.CULTURE, 47.2590, 11.3940, 10.0, 200, "Glockengießerei Innsbruck"),
        Venue("cult_goldenes_dachl", "Museum Goldenes Dachl", VenueCategory.CULTURE, 47.2687, 11.3933, 6.0, 150, "Altstadt Innsbruck"),
        Venue("cult_museum_voelker", "Museum der Völker Schwaz", VenueCategory.CULTURE, 47.3500, 11.7130, 10.0, 200, "Schwaz"),
        Venue("cult_stadtarchiv", "Stadtarchiv / Stadtmuseum Innsbruck", VenueCategory.CULTURE, 47.2680, 11.3940, 6.0, 150, "Badgasse Innsbruck"),
    )

    private val byId: Map<String, Venue> by lazy { venues.associateBy { it.id } }

    fun findById(id: String): Venue? = byId[id]

    /** true, wenn der Ort (noch) offizieller Freizeitticket-Partner ist. */
    fun isPartner(venueId: String): Boolean = byId.containsKey(venueId)
}

/** Besuch bei einem offiziellen Partner? Besuche bei ehemaligen Nicht-Partnern bleiben gespeichert, zählen aber nicht. */
val VisitEntity.isPartnerVisit: Boolean get() = VenueCatalog.isPartner(venueId)

/** Ersparnis, die in Summen und Statistiken zählt (0 bei Nicht-Partnern). */
val VisitEntity.countedSaving: Double get() = if (isPartnerVisit) savedAmount else 0.0