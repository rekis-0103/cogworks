# Gearhaven & Cogworks — Dokumen Arsitektur & Desain Sistem (v2.0)

> [!NOTE]
> **Single Source of Truth** untuk pengembangan server Minecraft **Gearhaven** dan plugin utamanya **Cogworks** (`me.rekis.cogworks`). Dokumen ini mencakup visi produk, desain gameplay, ekonomi & rantai produksi, pohon riset, sistem multiplayer, arsitektur teknis PaperMC, mesin kinetik, resource pack vanilla, persistensi data, keamanan, struktur monorepo, roadmap, strategi pengujian, kriteria kelulusan MVP, serta mitigasi risiko.

---

## 0. Evaluasi Rancangan Lama (v1.0) & Ringkasan Perubahan Besar

Sebelum menetapkan arsitektur v2.0, berikut evaluasi kritis terhadap rancangan sebelumnya (`v1.0`) beserta perubahan besar yang dilakukan dan alasan teknis/desainnya:

| Aspek pada Rancangan Lama (v1.0) | Kelemahan yang Ditemukan | Perubahan Besar di v2.0 | Alasan Perubahan |
| :--- | :--- | :--- | :--- |
| **Gameplay Loop & Tujuan Pemain** | Terlalu berfokus pada mekanik mesin tanpa menjelaskan *kenapa* pemain harus membangun pabrik besar atau untuk apa output produksi digunakan. | Menambahkan **Gameplay Design (8-Step Loop)**, **Production Chain & Material Economy**, **Non-Linear Research Tree (3 Spesialisasi)**, serta **Economy, Contracts & Megaproject**. | Tanpa sink/tujuan jangka panjang, server industrial cepat membosankan setelah mesin pertama menyala. |
| **Aspek Multiplayer** | Tidak membahas kepemilikan pabrik, kolaborasi perusahaan, perdagangan antar pemain, maupun keamanan inventory. | Menambahkan sistem **Company**, **Factory Ownership & RBAC Permissions**, **Shared Storage**, **B2B Trading**, **Global Market**, **Contracts**, dan **Megaproject**. | Gearhaven dirancang untuk dimainkan bersama teman; spesialisasi peran antar pemain adalah daya tarik utama. |
| **Klaim Teknis & Kemiripan** | Mengklaim *"60+ FPS"* dan *"95%–100% kemiripan Create Mod"* tanpa hasil benchmark nyata. | Menghapus seluruh angka klaim tak teruji; menggantinya dengan klasifikasi kelayakan Paper API (*Realistis / Terbatas / Eksperimental*), alternatif implementasi, dan protokol benchmark Spark. | Menjaga ekspektasi tetap jujur, terukur, dan berbasis bukti. |
| **Kinetic Math & Speed Conflict** | Menggunakan `float` (rentan drift pada rantai rasio panjang) dan menghancurkan blok otomatis (*auto-pop*) saat speed conflict. | Beralih ke **Exact Rational Arithmetic (`Rational(long num, long den)`)** dan **Safe Network Shutdown + Diagnostic Highlight** (tanpa menghancurkan blok). | Mencegah bug pembulatan, mencegah kehilangan mesin mahal/duplikasi item, serta menutup celah griefing via sambungan gir yang sengaja dibuat konflik. |
| **Visual, Hitbox & Collision** | Kurang tegas memisahkan batas collision fisik, raycast hitbox, dan visual `ItemDisplay`. | Memisahkan secara eksplisit **3 Lapisan**: Physical Collision (`BARRIER` / blok fisik), Interaction Layer (`Interaction` entity + raycast), dan Visual Layer (`ItemDisplay`/`BlockDisplay`). | `Display` dan `Interaction` entity di vanilla **tidak memiliki collision fisik**. |
| **Distribusi Resource Pack** | Menjadikan Embedded HTTP Server di dalam plugin sebagai jalur utama produksi. | Memprioritaskan **Gradle Auto-Build → HTTPS Static Hosting/CDN** dengan Paper/Adventure `ResourcePackRequest`; Embedded HTTP hanya opsi dev lokal. | HTTPS eksternal jauh lebih aman, mendukung TLS/CDN, tidak membuka port tambahan di server game, dan lebih andal untuk pemain publik. |
| **Persistensi & Skala Data** | YAML per-world cocok untuk prototipe kecil, tetapi rapuh untuk multiplayer, ekonomi, dan transaksi atomik. | Merancang **Hybrid Persistence** berbasis **SQLite (default) / PostgreSQL (skala besar)** dengan abstraksi DAO, async write-behind, dan transaksi atomik. | Mencegah korupsi data saat crash dan duplikasi item pada transaksi inventory/ekonomi. |
| **Identitas & Struktur Repo** | Root repo memakai `cogworks` dan mencampur identitas server dan plugin. | Memisahkan **Gearhaven** (Server Brand & root repo `gearhaven/`) dengan **Cogworks** (Plugin & package `me.rekis.cogworks`). | Memudahkan pengembangan multi-komponen (plugin, resource pack, server config, docs, CI/CD). |
| **Roadmap MVP** | Phase 1 lama hanya memiliki gir & Millstone minimal; Mechanical Press baru muncul di Phase 2. | Memasukkan **Millstone + Mechanical Press** langsung di **Phase 1 (Mechanical MVP)**, dan meletakkan Multiplayer/Research di **Phase 3** sebelum Fluid/Contraptions (Phase 4). | Pemain harus bisa langsung merasakan rantai produksi nyata sejak hari pertama MVP. |

---

## 1. Project Overview dan Vision

### Identitas Proyek
* **Server Brand**: **Gearhaven** — Server Minecraft survival-industrial multiplayer berbasis PaperMC.
* **Core Plugin**: **Cogworks** (`me.rekis.cogworks`) — Plugin utama yang menggerakkan sistem kinetik, mesin industri, logistik, riset, dan ekonomi industri.
* **Client Requirement**: **100% Minecraft Java Edition Vanilla** + **Server Resource Pack** (tanpa Forge, Fabric, NeoForge, atau mod client tambahan).

### Visi Proyek
Menghadirkan pengalaman *mechanical engineering* dan *industrial automation* yang terinspirasi dari **Create Mod** untuk pemain Minecraft vanilla. Gearhaven **bukan** sekadar plugin "mesin kotak GUI" yang menukar item A menjadi item B secara instan, melainkan dunia di mana pemain merancang jaringan poros, roda gigi, rasio kecepatan, manajemen beban tenaga (*Stress Units*), lini konveyor visual, hingga sistem logistik lintas pabrik bersama teman.

### Delapan Pilar Utama Gearhaven
1. **Mechanical Engineering** — Perancangan mekanik berbasis ruang 3D, sumbu putar, dan transmisi mekanis.
2. **Rotational Power & Kinetic System** — Tenaga rotasi (RPM & Stress Units) menggantikan listrik abstrak pada tahap awal hingga menengah.
3. **Mechanical Automation** — Pemrosesan material secara fisik di dunia game (giling, pres, campur, potong, bor).
4. **Item Logistics** — Pergerakan item nyata lewat belt, chute, depot, funnel, vault, hingga sistem paket.
5. **Contraptions** — Struktur mekanis bergerak dalam batas yang aman dan stabil di Paper API.
6. **Industrial Production** — Rantai produksi multi-tahap di mana setiap output memiliki fungsi strategis.
7. **Railway & Transportation** — Distribusi kargo antar zona/pabrik (direncanakan bertahap hingga fase eksperimental).
8. **Factory Building & Expansion** — Evolusi dari bengkel manual kecil menjadi korporasi industri yang membangun megaproject server.

### Fondasi Teknologi, Kredit & Lisensi
* **Stack Utama**: Paper API, Java 25, Gradle (Kotlin DSL), Vanilla Resource Pack (`item_model` modern), SQLite/PostgreSQL.
* **Kredit & Atribusi Resmi**: Proyek ini terinspirasi dari **Create Mod** karya **simibubi & The Create Team** (`https://github.com/Creators-of-Create/Create`). Seluruh penamaan item & blok utama diselaraskan persis dengan katalog Create Mod (dan dapat dilihat in-game melalui `/cogworks credits`).
* **Catatan Hukum & Lisensi**: Source code Create Mod resmi berlisensi **MIT**, sedangkan seluruh **aset visual dan audio (tekstur, model 3D, suara)** berstatus **All Rights Reserved**. Seluruh tekstur, model JSON, ikon, dan audio Cogworks dibuat **100% orisinal** dengan estetika *clockwork / steampunk industrial* agar legal dan aman didistribusikan.

---

## 2. Design Principles

1. **Zero Client Mod, Vanilla-First UX**: Semua fitur harus nyaman dimainkan di client vanilla murni tanpa workaround yang membingungkan pemain awam.
2. **Kinetics-First, Not Magic-Box GUI**: Pemain melihat gir berputar, sabuk berjalan, dan mesin bekerja di dunia nyata; GUI hanya dipakai untuk konfigurasi kompleks (Research Tree, Company, Market, Filter).
3. **No Dead Items (Purposeful Economy)**: Setiap material dan komponen yang diproduksi mesin wajib memiliki minimal satu kegunaan konkret (crafting mesin, upgrade, riset, kontrak, pasar, atau megaproject).
4. **Multiplayer Interdependence**: Tidak ada kewajiban satu pemain membangun seluruh rantai industri sendirian; sistem spesialisasi, Company, dan perdagangan membuat kolaborasi jauh lebih efisien.
5. **Honest Engineering Over Hype**: Tidak menjanjikan fitur yang secara fundamental bertentangan dengan arsitektur server-side PaperMC, tidak mengarang angka performa sebelum diuji, dan menandai asumsi secara transparan.
6. **Strict Separation of Concerns**: Memisahkan total antara *Domain Logic* (murni Java), *World/Machine Runtime*, *Collision/Interaction*, *Visual Rendering*, dan *Persistence*.
7. **Safe Failure Modes**: Konflik jaringan kinetik, chunk unload, atau server crash tidak boleh menghancurkan mesin pemain secara diam-diam atau memicu duplikasi item.
8. **Avoid Overengineering in MVP, Avoid Rewrite Later**: Implementasi MVP tetap ramping, tetapi antarmuka kunci (`MachineBehavior`, `StorageRepository`, `OwnershipGuard`, `Rational`) dirancang sejak awal agar ekspansi Phase 2–5 berjalan aditif tanpa rewrite besar.

---

## 3. Gameplay Design dan Core Gameplay Loop

### Core Gameplay Loop (8 Tahap Terhubung)

```mermaid
flowchart TD
    S1["1. Gather Resources\n(Tambang Ore, Andesite, Kayu, Air)"] --> S2["2. Process Materials\n(Crushing, Milling, Smelting, Alloying)"]
    S2 --> S3["3. Manufacture Components\n(Pressing Sheet, Gearset, Tubes, Plates)"]
    S3 --> S4["4. Build Machines & Factories\n(Rakit Drivetrain, RPM/SU, Lini Produksi)"]
    S4 --> S5["5. Automate Production\n(Belt, Depot, Funnel, Chute, Auto-Feed)"]
    S5 --> S6["6. Fulfill Industrial Contracts\n(Kirim Kuota ke Server/Market/Company)"]
    S6 --> S7["7. Unlock New Technologies\n(Poin Riset + Komponen -> Research Tree)"]
    S7 --> S8["8. Expand Industrial Infrastructure\n(Tier Baru, Cabang Pabrik, Megaproject)"]
    S8 -->|"Membuka Material & Skalabilitas Baru"| S1
```

### Penjelasan & Tujuan Setiap Tahap
| Tahap | Aktivitas Pemain | Tujuan & Insentif Langsung |
| :--- | :--- | :--- |
| **1. Gather Resources** | Menambang Iron, Copper, Zinc, Coal, Andesite, Redstone, Quartz, serta menebang kayu dan mencari sumber air/lava. | Mendapatkan bahan baku mentah untuk memulai mesin generasi awal dan memberi makan pabrik. |
| **2. Process Materials** | Mengolah ore mentah lewat Millstone/Crusher menjadi *Processed Ore* (yield lebih tinggi dibanding smelting langsung) dan meleburnya menjadi ingot/alloy. | Meningkatkan efisiensi hasil tambang (mis. 1 Ore → 1.5–2× hasil rata-rata) dan membuka material paduan (Andesite Alloy, Brass, Steel). |
| **3. Manufacture Components** | Menekan ingot menjadi *Sheet*, merakit *Gearset*, *Electron Tube*, *Precision Mechanism*, dan *Boiler Plate*. | Menciptakan komponen standar yang menjadi blok penyusun seluruh mesin dan riset tingkat lanjut. |
| **4. Build Machines & Factories** | Merancang tata letak pabrik: menyeimbangkan *Stress Capacity* (Water Wheel → Windmill → Steam) dengan kebutuhan RPM berbagai mesin. | Tantangan *spatial engineering* nyata: bagaimana menyalurkan tenaga dengan rapi tanpa overstress atau speed conflict. |
| **5. Automate Production** | Menghubungkan mesin dengan Belt, Depot, Chute, Funnel, dan Storage Vault agar produksi berjalan kontinu tanpa klik manual. | Mengubah tenaga manual menjadi *throughput* otomatis (item/menit) yang konsisten. |
| **6. Fulfill Industrial Contracts** | Mengemas hasil produksi untuk memenuhi kontrak server berkala, pesanan pemain lain, atau menjual ke Global Market. | Sumber utama **Industrial Credits (IC)**, **Reputasi Company**, dan **Research Points (RP)**. |
| **7. Unlock New Technologies** | Membelanjakan Research Points + menyerahkan *Research Kit* (komponen nyata!) pada **Research Tree**. | Membuka resep baru, mesin tier lebih tinggi, upgrade kecepatan/efisiensi, serta jalur spesialisasi. |
| **8. Expand Industrial Infrastructure** | Membangun pabrik terdistribusi, jaringan logistik antar bangunan, dan menyumbang komponen untuk **Server Megaproject**. | Tujuan *endgame* sosial & permanen yang mengubah dunia Gearhaven bagi seluruh pemain. |

### Perjalanan Pemain: Dari Penambang Pemula ke Pemilik Korporasi Industri
1. **Jam Pertama (Workshop Manual)**: Pemain menambang Iron Ore dan Andesite, membuat *Andesite Alloy*, merakit *Hand Crank* / *Water Wheel* pertama, lalu menghubungkan *Shaft* dan *Cogwheel* ke **Millstone** dan **Mechanical Press**. Pemain mulai merasakan manfaat menggiling ore & menekan *Iron Sheet*.
2. **Hari 2–4 (Otomasi Awal)**: Pemain membuka **Belt**, **Depot**, **Chute**, dan **Funnel**. Dari memproses satu per satu secara manual, kini bijih besi masuk ke peti input, otomatis digiling, dilebur, ditekan menjadi *Iron Sheet*, lalu disimpan di peti output. Pemain mulai menyelesaikan *Basic Industrial Contracts* untuk mendapatkan modal & poin riset.
3. **Minggu 1–2 (Spesialisasi & Company)**: Pemain bergabung atau mendirikan **Company** bersama 3 teman. Mereka membagi fokus riset: satu mengambil *Mechanical Engineering* (Steam & Crushing), satu mengambil *Electrical Engineering* (Brass, Electron Tube, Speed Controller), satu mengambil *Logistics* (Vault, Package Network). Mereka mulai berdagang komponen antar pabrik.
4. **Endgame (Industrial Empire & Megaproject)**: Pabrik bertenaga **Steam Engine** memproduksi ratusan komponen per jam, memasok *High-Tier Contracts*, mendominasi *Production Leaderboard*, dan bersama seluruh server menyelesaikan **Gearhaven Megaproject** (misalnya *Grand Clocktower* yang memberi buff utilitas server atau *Central Foundry Hub*).

---

## 4. Production Chain dan Material Economy

Setiap material diklasifikasikan ke dalam **7 kategori terstruktur**. Tidak ada item dekoratif kosong tanpa kegunaan di dalam rantai produksi.

### Katalog Material & Kegunaan

| Kategori | Material | Sumber | Mesin Pemroses | Output / Recipe Ringkas | Kegunaan Output & Pemakai |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **1. Raw Materials** | Iron / Copper / Zinc Ore, Coal, Andesite, Redstone, Quartz, Logs | Mining / World Gen / Forestry | Millstone, Crushing Wheels, Furnace, Saw | Bahan mentah menuju Processed Materials & Alloy | Input utama seluruh lini industri; *Zinc Ore* diperoleh melalui custom ore drop / stone-processing (verifikasi strategi di Bagian 12). |
| **2. Processed Materials** | **Processed Iron / Copper / Zinc** | Raw Ore | Millstone (1.25×) / Crushing Wheels (1.75×) | `1 Raw Ore -> 1–2 Processed Ore` → Furnace → Ingot | Meningkatkan yield ingot; syarat efisiensi pabrik menengah-atas. |
| **2. Processed Materials** | **Andesite Alloy** | Andesite + Iron/Zinc Nugget | Crafting (awal) / Mixer (hemat bahan) | `2 Andesite + 2 Iron Nugget -> 2 Alloy` | Bahan utama semua mesin Tier 1 (Shaft, Gearbox, Press, Millstone, Belt). |
| **2. Processed Materials** | **Brass Ingot** | Copper Ingot + Zinc Ingot | Mechanical Mixer + Basin + Heated Blaze Burner | `1 Copper + 1 Zinc (Heated) -> 2 Brass Ingot` | Membuka seluruh mesin Tier 3 (Automation, Smart Filter, Speed Controller). |
| **2. Processed Materials** | **Steel Ingot** | Processed Iron + Coal Coke/Charcoal | Heated Mixer / Industrial Foundry | `2 Processed Iron + 2 Coal (Heated) -> 1 Steel Ingot` | Bahan struktur Tier 4–5 (Steam Boiler, Crushing Wheels, Railway, Megaproject). |
| **2. Processed Materials** | **Treated Wood** | Stripped Logs + Oil/Creosote atau Saw | Mechanical Saw / Spout | `1 Stripped Log -> 4 Treated Planks` | Casing tahan beban, Water Wheel besar, gerbong & bantalan rel. |
| **3. Industrial Components** | **Iron / Copper / Brass Sheet** | Ingot terkait | Mechanical Press (di atas Depot/Belt) | `1 Ingot -> 1 Sheet` | Bahan wajib casing, Fluid Tank, Pipe, Funnel, Deployer, dan Basic Contracts. |
| **3. Industrial Components** | **Steel Plate & Reinforced Frame** | Steel Ingot + Andesite Alloy | Mechanical Press (Compacting / Double Press) | `2 Steel Ingot -> 1 Steel Plate`; `4 Plate + 4 Alloy -> Frame` | Mesin Tier 4–5, Boiler bertekanan, Structural Megaproject Modules. |
| **3. Industrial Components** | **Boiler Casing** | Copper Sheet + Steel Plate | Mechanical Crafter / Press | `2 Copper Sheet + 2 Steel Plate -> 2 Boiler Casing` | Membangun Steam Engine & Heat Exchanger. |
| **4. Mechanical Components** | **Shaft, Cogwheel, Large Cogwheel** | Andesite Alloy + Planks | Crafting / Saw + Assembler | Transmisi kinetik standar | Fondasi setiap jaringan kinetik dan komponen internal mesin kompleks. |
| **4. Mechanical Components** | **Precision Gearset** | Brass Sheet + Cogwheel + Shaft | Mechanical Crafter / Sequenced Assembly | `1 Brass Sheet + 2 Cogwheel + 1 Shaft -> 1 Precision Gearset` | Syarat crafting Rotation Speed Controller, Mechanical Arm, dan Machine Speed Upgrade. |
| **4. Mechanical Components** | **Belt Canvas / Mechanical Belt** | Dried Kelp / Leather / Wool | Mechanical Press | `6 Dried Kelp -> 1 Belt` | Transportasi item horizontal/miring & bahan dasar Chain/Conveyor. |
| **4. Mechanical Components** | **High-Torque Flywheel** | Brass Ingot + Steel Plate | Mechanical Crafter | `4 Brass + 2 Steel Plate + 1 Shaft -> 1 Flywheel` | Upgrade kapasitas Stress/stabilitas Steam Engine & kontrak Tier 4. |
| **5. Electrical Components** | **Copper Wire Coil** | Copper Sheet | Mechanical Saw / Press + Spool | `2 Copper Sheet -> 4 Wire Coil` | Bahan Electron Tube, Redstone Relay, dan jalur riset Electrical. |
| **5. Electrical Components** | **Polished Rose Quartz** | Quartz + Redstone | Sandpaper (manual) / Deployer + Millstone | `1 Quartz + 4 Redstone -> Rose Quartz -> Polished` | Komponen inti Electron Tube & Smart Logistics. |
| **5. Electrical Components** | **Electron Tube** | Polished Rose Quartz + Iron Sheet + Wire Coil | Crafting / Mechanical Crafter | `1 Polished Rose Quartz + 1 Iron Sheet + 1 Coil -> 1 Tube` | Syarat utama mesin Tier 3 (Deployer, Brass Funnel, Smart Chute, Speed Controller). |
| **5. Electrical Components** | **Control Circuit** | Electron Tube + Brass Sheet + Wire Coil | Sequenced Assembly (Press + Deployer) | `2 Tube + 1 Brass Sheet + 2 Coil -> 1 Control Circuit` | Factory Gauge, Research Pack Tier 4, Machine Efficiency Upgrade. |
| **6. Advanced Materials** | **Precision Mechanism** | Gold/Brass Sheet + Cogwheel + Iron Nugget | Sequenced Assembly (3 tahap: Deploy → Deploy → Press) | `1 Brass Sheet + Gear + Nugget -> 1 Precision Mechanism` | Komponen kunci Tier 3–4 (Mechanical Arm, Speed Controller, Steam Valve). |
| **6. Advanced Materials** | **Steam Core** | Boiler Casing + Precision Mechanism + Steel Plate | Mechanical Crafter (3×3) | `4 Boiler Casing + 2 Precision Mech + 2 Steel Plate + 1 Blaze Core` | Inti Steam Engine, kontrak High-Tier, dan Megaproject Phase 2. |
| **7. Final Products** | **Research Data Pack (Tier 1–5)** | Kombinasi komponen tiap tier | Mechanical Crafter / Research Bench | Contoh Tier 2: `4 Iron Sheet + 4 Cogwheel + 2 Copper Coil` | Dikonsumsi untuk membuka node pada **Research Tree** (sink permanen komponen!). |
| **7. Final Products** | **Machine Upgrade Modules** | Precision Gearset / Control Circuit / Steel Plate | Mechanical Crafter | *Torque Module*, *Efficiency Module*, *Filter Module* | Dipasang ke mesin untuk mengurangi Stress Impact atau mempercepat proses. |
| **7. Final Products** | **Contract Supply Crates** | Item spesifik permintaan kontrak | Packager / Packing Bench | `1 Crate = 64–256 unit komponen` | Disetor ke Terminal Kontrak untuk Industrial Credits (IC) & Reputasi Company. |
| **7. Final Products** | **Megaproject Modules** | Steel Frame + Steam Core + Control Circuit | Mechanical Crafter | *Clockwork Frame*, *Turbine Rotor*, *Rail Bridge Segment* | Disumbangkan bersama seluruh server untuk menyelesaikan Megaproject Gearhaven. |

### Contoh Konkret Rantai Produksi (Early → Mid → Endgame)

```mermaid
flowchart LR
    subgraph Early["Early Game: Iron Sheet Chain"]
        IO["Iron Ore"] -->|"Millstone"| PI["Processed Iron"]
        PI -->|"Furnace / Fan Blast"| II["Iron Ingot"]
        II -->|"Mechanical Press"| IS["Iron Sheet"]
        IS --> MC["Andesite Machines & Tier 1 Contracts"]
    end

    subgraph Mid["Mid Game: Brass & Electron Tube Chain"]
        CU["Copper + Zinc"] -->|"Heated Mixer + Basin"| BR["Brass Ingot"]
        BR -->|"Mechanical Press"| BS["Brass Sheet"]
        RQ["Rose Quartz + Wire Coil + Iron Sheet"] -->|"Assembler"| ET["Electron Tube"]
        BS --> PM["Precision Mechanism"]
        ET --> CTRL["Control Circuit / Speed Controller"]
    end

    subgraph End["Endgame: Steam & Megaproject Chain"]
        ST["Steel Plate + Boiler Casing"] --> SC["Steam Core"]
        PM --> SC
        CTRL --> MPM["Megaproject Structural Module"]
        SC --> MPM
        MPM --> MEGA["Gearhaven Grand Clocktower / Central Rail Hub"]
    end
```

---

## 5. Technology Progression dan Research Tree

### Evaluasi Susunan Tier Referensi
Enam tier yang diusulkan (*Primitive → Andesite → Copper → Brass → Steam → Advanced Manufacturing*) **sangat tepat dan natural**, dengan **dua penyempurnaan desain penting**:
1. **Tier 0 (Primitive / Basic Engineering) dibuat ringkas (15–30 menit)** agar berfungsi sebagai *onboarding* cepat menuju tenaga rotasi pertama, bukan fase grinding lambat sebelum merasakan keseruan Create.
2. **Mulai Tier 2 ke atas, pohon teknologi bercabang (Non-Linear)** menjadi **3 Jalur Spesialisasi** agar pemain dan anggota Company dapat memilih fokus berbeda tanpa dipaksa membuka semua node secara berurutan:
   * **Branch A — Mechanical Engineering** (Torsi, Generator Tinggi, Crushing, Contraptions).
   * **Branch B — Electrical & Control Engineering** (Rose Quartz, Electron Tube, Speed Control, Smart Filtering, Factory Gauge).
   * **Branch C — Industrial Logistics & Transport** (Belt Lanjut, Item Vault, Package & Chain Conveyor, Inter-Factory Cargo & Railway).

### Tabel Progresi Tier Teknologi

| Tier | Nama Tier | Syarat Unlock | Material Utama | Teknologi & Mesin Baru | Resep Baru Kunci | Target Produksi & Tujuan |
| :---: | :--- | :--- | :--- | :--- | :--- | :--- |
| **Tier 0** | **Basic Engineering** | Awal bermain | Wood, Stone, Iron, Andesite | Andesite Alloy, Wrench, Engineer's Goggles, Hand Crank, Shaft, Cogwheel | Crafting Alloy, Shaft, Cogwheel, Hand Crank | Memahami sumbu putar, RPM, dan membaca HUD Goggles. |
| **Tier 1** | **Andesite Mechanics** | Selesaikan Tutorial / 1× Basic Research Pack | Andesite Alloy, Planks, Iron | Water Wheel, Large Cogwheel, Gearbox, Clutch, Gearshift, **Millstone**, **Mechanical Press** | Pressing Sheets, Milling Ore/Grain | Membangun generator pasif pertama dan memproduksi Iron Sheet & Processed Ore secara konsisten. |
| **Tier 2** | **Copper & Industrial Processing** | Research Tier 2 (Iron Sheet + Copper + 500 IC) | Copper, Iron Sheet, Dried Kelp, Coal | Mechanical Belt, Depot, Chute, Andesite Funnel, Encased Fan, Mechanical Drill/Saw, Basic Fluid Pipe/Tank, Basin, Mechanical Mixer, Blaze Burner | Bulk Washing/Blasting, Mixing Alloys, Belt Logistics | Mengotomatiskan lini produksi tanpa klik manual & mulai memproduksi **Brass** & **Steel**. |
| **Tier 3** | **Brass & Precision Automation** | Research Tier 3 (Brass Sheet + Electron Tube + 2.500 IC) | Brass, Rose Quartz, Steel, Gold | Rotation Speed Controller, Brass Funnel/Tunnel, Deployer, Mechanical Crafter, Mechanical Arm, Item Vault, Crushing Wheels | Precision Mechanism, Control Circuit, Ore Crushing 1.75× | Membangun pabrik multi-mesin presisi tinggi & mulai mensuplai kontrak Company menengah. |
| **Tier 4** | **Steam & High-Power Industry** | Research Tier 4 (Precision Mech + Steel Plate + 10.000 IC) | Steel Plate, Boiler Casing, Copper, Blaze Fuel | Windmill Bearing, Steam Engine + Boiler Multiblock, Machine Upgrade Modules, Packager, Chain Conveyor, Frogport, Factory Gauge, Basic Contraptions (Bearing, Pulley, Piston) | Steam Core, Machine Upgrades, Automated Package Routing | Menyediakan ribuan SU untuk pabrik berskala besar & otomatisasi logistik lintas ruangan. |
| **Tier 5** | **Advanced Manufacturing & Endgame** | Research Tier 5 (Steam Core + Control Circuit + 50.000 IC) | Steam Core, Control Circuit, Reinforced Frame | High-Tier Assembly Lines, Advanced Megaproject Fabricator, Experimental Cargo Railway / Moving Contraptions Lanjutan | Megaproject Structural Modules, Tier 5 Master Contracts | Membangun infrastruktur kolaboratif server (**Megaproject**), dominasi Global Market, dan ekspansi jaringan antar pabrik. |

### Diagram Research Tree (Non-Linear dengan 3 Spesialisasi)

```mermaid
flowchart TD
    T0["Tier 0: Basic Engineering\n(Hand Crank, Shaft, Cog, Goggles)"] --> T1["Tier 1: Andesite Mechanics\n(Water Wheel, Millstone, Press)"]
    T1 --> T2["Tier 2: Copper & Automation Core\n(Belt, Depot, Funnel, Mixer, Fan)"]

    T2 --> BA1["Branch A1: Heavy Mechanics\n(Drill, Saw, Crushing Wheels)"]
    T2 --> BB1["Branch B1: Rose Quartz Electronics\n(Electron Tube, Smart Filter, Brass Funnel)"]
    T2 --> BC1["Branch C1: Bulk Logistics\n(Item Vault, Smart Chute, Sorting Tunnels)"]

    BA1 --> BA2["Branch A2: High-Power & Contraptions\n(Windmill, Steam Engine, Bearing/Pulley)"]
    BB1 --> BB2["Branch B2: Precision Control\n(Speed Controller, Deployer, Mech Crafter, Arm)"]
    BC1 --> BC2["Branch C2: Networked Distribution\n(Packager, Chain Conveyor, Frogport, Factory Gauge)"]

    BA2 --> T5["Tier 5: Advanced Manufacturing & Megaproject\n(Steam Core, Megaproject Modules, Exp. Railway)"]
    BB2 --> T5
    BC2 --> T5
```

### Contoh Konkret Jalur Research Progression
* **Pemain Spesialis Mekanik**: Membuka `Tier 0 → Tier 1 → Tier 2 → Branch A1 (Crushing Wheels & Drill) → Branch A2 (Steam Engine)`. Ia memiliki surplus daya ribuan SU dan produksi *Processed Ore* serta *Steel Plate* terbesar di server, tetapi membeli *Electron Tube* dan *Control Circuit* dari teman yang mengambil Branch B!
* **Mekanisme Unlock Research**: Pemain membuka GUI `/cogworks research`, memilih node yang syarat induknya terpenuhi, lalu menyetor **Research Points** (diperoleh dari kontrak & milestone produksi) **dan** **Research Data Pack** (item fisik buatan pabrik). Dengan demikian riset selalu membutuhkan pabrik nyata, bukan sekadar AFK menunggu uang.

---

## 6. Multiplayer dan Economy System

Gearhaven dirancang agar bermain bersama teman jauh lebih kaya dibanding bermain solo.

### 9 Subsistem Multiplayer & Ekonomi

1. **Factory Ownership**: Setiap blok mesin Cogworks menyimpan `owner_uuid` dan opsional `company_id`. Hanya pemilik atau anggota Company berizin yang bisa membuka konfigurasi, memutar dengan Wrench, atau membongkar mesin.
2. **Factory Permissions (RBAC)**:
   * `OWNER`: Akses penuh, hapus/transfer kepemilikan, kelola anggota, tarik kas Company.
   * `ENGINEER`: Memasang/memodifikasi/membongkar mesin, mengubah resep & jaringan kinetik.
   * `OPERATOR`: Memasukkan/mengambil item dari Depot/Vault/Input-Output, mengaktifkan Clutch/Gearshift, mengirim kontrak.
   * `VISITOR`: Hanya dapat melihat mesin & membaca Goggles HUD (tidak bisa memodifikasi atau mengambil item).
3. **Company / Corporation System**:
   * Pemain dapat membuat Company (`/company create <nama>`), memiliki **Company Bank (IC)**, **Shared Research Pool** (opsional konfigurable: riset dibagi ke seluruh anggota Company atau individual dengan *Blueprint Sharing*), serta **Company Claims** untuk melindungi area pabrik.
4. **Shared Storage**:
   * **Company Vault** & peti yang ditandai *Company-Linked* dapat diakses sesuai role (`OPERATOR` ke atas) dengan **Transaction Audit Log** (siapa mengambil/menyimpan item apa dan kapan) untuk mencegah drama kehilangan barang antar teman.
5. **Player Trading & B2B Supply Contracts**:
   * Safe Trade GUI (`/trade <player>`) untuk tukar item/IC secara atomik.
   * **B2B Supply Contract**: Company A bisa membuat pesanan rutin kepada Company B (mis. *"Beli 512 Electron Tube @ 45 IC/unit dalam 48 jam"*) dengan sistem *escrow* (dana ditahan server sampai barang terkirim).
6. **Global Market (Industrial Exchange)**:
   * Pasar berbasis *Order Book* (Buy Orders & Sell Orders) untuk material & komponen standar. Harga terbentuk dari suplai & permintaan pemain, dengan *price floor/ceiling* ringan dari kontrak NPC agar ekonomi tidak mati saat jumlah pemain sedikit.
7. **Industrial Contracts (Server Sink Utama)**:
   * Kontrak harian, mingguan, dan kontrak tier dari *Gearhaven Trade Authority* (mis. *"Kirim 256 Iron Sheet & 64 Precision Gearset"*). Hadiah: **Industrial Credits (IC)**, **Research Points**, dan **Company Reputation**.
   * Menjadi **item sink permanen** agar kelebihan produksi pabrik otomatis tidak menyebabkan hiperinflasi.
8. **Production Leaderboard**:
   * Papan peringkat mingguan & musiman untuk: *Total Contracts Fulfilled*, *Megaproject Contribution*, *Highest Verified Stress Network*, dan *Top Manufacturing Company*.
9. **Shared Industrial Megaproject**:
   * Proyek kolaboratif skala server bertahap (mis. **Tahap 1: Pondasi Central Foundry**, **Tahap 2: Gearhaven Grand Clocktower**, **Tahap 3: Regional Rail Terminal**).
   * Membutuhkan puluhan ribu komponen lintas-tier dari seluruh pemain/Company. Setiap tahap yang selesai membuka fasilitas publik baru (mis. teleporter stasiun publik, diskon pajak pasar, atau monumen bergerak di spawn).

### Contoh Konkret Skenario Multiplayer (4 Pemain)
> **Company "Ironvale Works"** beranggotakan 4 teman yang membagi spesialisasi:
> * **Pemain A (Mining & Ore Processing — Branch A1)**: Mengoperasikan tambang otomatis dengan *Mechanical Drill* dan lini *Crushing Wheels* + *Bulk Washing*. Ia mengirim *Processed Iron*, *Copper*, dan *Zinc* ke Shared Vault atau menjualnya ke Pemain B.
> * **Pemain B (Metallurgy & Heavy Pressing — Branch A2)**: Mengelola pabrik *Blaze Burner + Mixer* dan *Steam-Powered Press* untuk memproduksi massal **Brass Ingot**, **Steel Plate**, dan **Boiler Casing**.
> * **Pemain C (Electronics & Precision — Branch B1–B2)**: Membeli *Brass Sheet* dan *Copper Wire* dari Pemain B, lalu menjalankan lini *Sequenced Assembly* untuk memproduksi **Electron Tube**, **Control Circuit**, dan **Precision Mechanism**.
> * **Pemain D (Logistics, Operations & Trade — Branch C1–C2)**: Merancang *Item Vault*, *Packager*, dan *Chain Conveyor* yang menyatukan output ketiganya, memantau *Global Market*, menerima *Industrial Contracts* bernilai tinggi, membagi profit ke kas Company, dan menyetor *Megaproject Modules*.

### Proteksi Wilayah, Kepemilikan & Keamanan Inventory
* **Factory Claim Protection**: Wilayah pabrik diklaim per-chunk (atau integrasi hook dengan WorldGuard/GriefPrevention jika terpasang) — menolak ledakan TNT/Creeper, dorongan Piston vanilla ke mesin Cogworks, dan pengambilan item oleh pemain luar.
* **Anti-Hopper Theft**: Hopper/Minecart Hopper milik non-anggota tidak dapat menyedot item dari mesin, Depot, atau Vault yang terproteksi.
* **Atomic Inventory Locking**: Seluruh interaksi GUI/Trade/Market/Contract menggunakan validasi stok server-side atomik dalam satu tick agar mustahil terjadi *race condition* atau duplikasi.

---

## 7. Machine Catalog dan Feature Classification

Seluruh fitur dibagi dalam 4 domain utama dengan klasifikasi prioritas dan kelayakan teknis jujur untuk **Paper API**.

### Domain A — Mechanical System (Kinetics & Power)
| Fitur | Prioritas | Kelayakan Paper API | Catatan & Alternatif Implementasi |
| :--- | :--- | :--- | :--- |
| **Rotational Power (RPM & SU)** | **Wajib MVP (P1)** | Realistis | Pure-Java Kinetic Graph Solver berbasis `Rational`. |
| **Shaft, Cogwheel, Large Cogwheel** | **Wajib MVP (P1)** | Realistis | `ItemDisplay` quaternion interpolation + aturan meshing ortogonal/diagonal/90°. |
| **Gearbox & Vertical Gearbox** | **Wajib MVP (P1)** | Realistis | Static cage housing + rotating core; 4 port tegak lurus. |
| **Hand Crank & Water Wheel (Normal/Large)** | **Wajib MVP (P1)** | Realistis | Deteksi air di bidang tegak lurus sumbu; Hand Crank timer berbasis tick. |
| **Clutch & Gearshift** | **Versi Pertama (P1/P2)** | Realistis | Kontrol Redstone pada edge graf (disconnect / invert sign) dengan rate-limit anti-spam. |
| **Rotation Speed Controller** | **Versi Pertama (P3)** | Realistis | Mengatur rasio target RPM secara presisi via UI/klik kanan + syarat Large Cogwheel. |
| **Windmill Bearing + Sails** | **Versi Lanjutan (P4)** | Terbatas | **Alternatif**: Menghitung blok sail valid pada radius tertentu lalu mengubahnya menjadi grup `BlockDisplay` berputar (tanpa collision dinamis pada bilah yang sedang berputar). |
| **Steam Engine + Boiler** | **Versi Lanjutan (P4)** | Realistis | Multiblock Fluid Tank + sensor panas Blaze Burner + suplai air → output SU tertinggi. |

### Domain B — Automation System (Processing & Item Handling)
| Fitur | Prioritas | Kelayakan Paper API | Catatan & Alternatif Implementasi |
| :--- | :--- | :--- | :--- |
| **Millstone** | **Wajib MVP (P1)** | Realistis | Penggilingan dengan progress bar/partikel & kecepatan proporsional terhadap RPM; di P2 mendukung auto-input/output. |
| **Mechanical Press** | **Wajib MVP (P1)** | Realistis | Menekan ingot di atas Depot/Belt menjadi Sheet dengan animasi hentakan `ItemDisplay` vertikal. |
| **Depot** | **Wajib MVP / Awal P2** | Realistis | Menahan 1 stack item visual (`ItemDisplay`) tanpa despawn untuk diproses Press/Deployer. |
| **Mechanical Belt** | **Versi Pertama (P2)** | Realistis | Segmen belt antara 2 Shaft; memindahkan item visual sepanjang jalur & mendorong entity ringan. |
| **Chute & Funnel (Andesite/Brass)** | **Versi Pertama (P2/P3)** | Realistis | Transfer vertikal/horizontal ke inventory vanilla (Chest/Barrel) & Cogworks Vault/Belt; Brass Funnel mendukung item filter. |
| **Mechanical Mixer + Basin + Blaze Burner** | **Versi Pertama (P2/P3)** | Realistis | Basin menyimpan multi-slot item + cairan; Mixer beranimasi naik-turun & berputar; Blaze Burner cek status bahan bakar. |
| **Encased Fan** | **Versi Pertama (P2)** | Realistis | Raycast koridor udara di depan fan; deteksi katalis (Water/Fire/Lava/Soul Fire) untuk Bulk Processing pada item di Depot/Belt/tanah. |
| **Mechanical Drill & Mechanical Saw** | **Versi Pertama (P2)** | Realistis | Versi stasioner menghancurkan blok/pohon di depannya sesuai RPM & izin claim pemilik; versi bergerak masuk domain Contraption. |
| **Crushing Wheels** | **Versi Lanjutan (P3/P4)** | Realistis | Pasangan 2 roda berlawanan arah dengan zona pemroses di celah tengah (deteksi item jatuh / input chute). |
| **Mechanical Crafter & Deployer** | **Versi Lanjutan (P3/P4)** | Terbatas | **Alternatif Deployer**: Tidak memakai fake-player penuh yang rawan bug anti-cheat/claim; memakai *Action Handler* terkontrol (place block, use item, recipe sequencing) dengan validasi ownership. |
| **Mechanical Arm** | **Versi Lanjutan (P4)** | Realistis | Menyimpan daftar koordinat input/output terpilih; animasi lengan berputar (`ItemDisplay` articulated) memindahkan item antar titik. |

### Domain C — Contraption System (Moving Structures)
| Fitur | Prioritas | Kelayakan Paper API | Catatan & Alternatif Implementasi |
| :--- | :--- | :--- | :--- |
| **Mechanical Bearing (Rotasi Sederhana)** | **Versi Lanjutan (P4)** | Terbatas | **Alternatif**: Mengubah struktur blok yang di-glue menjadi `BlockDisplay` berputar. Saat bergerak, blok tidak memiliki collision dinamis solid (hanya visual + efek aktor); saat berhenti, blok kembali menjadi solid di grid (snap-to-grid). |
| **Mechanical Piston & Mechanical Door** | **Versi Lanjutan (P4)** | Terbatas | **Alternatif**: Menggeser struktur blok linier sepanjang sumbu dengan animasi `BlockDisplay` selama transisi lalu menempel solid kembali pada posisi akhir (sangat ideal untuk pintu pabrik raksasa & jembatan tarik). |
| **Rope Pulley & Elevator Pulley** | **Versi Lanjutan (P4)** | Terbatas | **Alternatif**: Lift menggunakan platform `BlockDisplay` + invisible seat/platform support terbatas (mis. `Shulker` / entity passenger) agar pemain tidak jatuh menembus lantai saat lift bergerak vertikal. |
| **Moving Drill / Harvester Rig** | **Eksperimental (P5)** | Eksperimental | Rig bergerak yang mengecek blok di lintasan dan menghancurkan/memanen secara bertahap dengan batasan ukuran struktur & batas chunk loaded. |

### Domain D — Logistics System (Storage, Packages & Rail)
| Fitur | Prioritas | Kelayakan Paper API | Catatan & Alternatif Implementasi |
| :--- | :--- | :--- | :--- |
| **Item Vault** | **Versi Pertama (P3)** | Realistis | Struktur multiblock kuboid hingga batas ukuran (mis. 3×3×9) dengan inventori virtual di DB + akses melalui Funnel/Chute. |
| **Package System (Packager, Address, Factory Gauge)** | **Versi Lanjutan (P4)** | Realistis | Item dikemas menjadi item `Cardboard Package` (data isi tersimpan aman dengan UUID/NBT tervalidasi, anti-nested-shulker) + alamat tujuan routing. |
| **Chain Conveyor & Frogport** | **Versi Lanjutan (P4)** | Realistis | Jalur garis lurus antar node tiang; paket meluncur via `ItemDisplay` interpolasi; Frogport memuat/membongkar paket sesuai alamat. |
| **Railway, Train & Cargo Transportation** | **Eksperimental (P5)** | Eksperimental | **Alternatif Realistis**: Client vanilla tidak mendukung kereta multi-blok berspline dengan collision solid. Implementasi menggunakan **Virtual Schedule Rail / Spline Visual Train**: rel menentukan rute graf, kereta dirender sebagai rangkaian `BlockDisplay` + kursi penumpang (`ArmorStand`/invisible vehicle seat) untuk pemain, dan kargo dipindahkan secara deterministik antar **Train Station** (termasuk simulasi perjalanan lintas unloaded chunk secara virtual!). |

---

## 8. Technical Architecture

Arsitektur plugin `Cogworks` memisahkan secara ketat 5 lapisan independen sehingga logika inti dapat diuji tanpa menyalakan server Minecraft, sementara visual dan penyimpanan dapat diganti/dioptimasi tanpa mengubah mekanik mesin.

```mermaid
flowchart TB
    subgraph L1["1. Domain & Simulation Layer (Pure Java — Unit Testable)"]
        KNS["KineticNetworkSolver\n(Exact Rational Math)"]
        RE["RecipeEngine\n(Data-Driven JSON)"]
        TECH["Research & Economy Domain\n(Contracts, Market, Company Rules)"]
    end

    subgraph L2["2. World & Machine Runtime Layer (Paper Adapter)"]
        MR["MachineRegistry\n(Definitions & Behavior Strategies)"]
        CS["Centralized Tick Scheduler\n(Single Master Loop, Staggered Buckets)"]
        CLM["ChunkLifecycleManager\n(ChunkLoad / ChunkUnload, Zero Force-Load)"]
    end

    subgraph L3["3. Interaction & Security Layer"]
        OG["Ownership & Permission Guard\n(Owner, Company RBAC, Claims)"]
        HIT["Hitbox & Interaction Router\n(Physical Block + Interaction Entity + Raycast)"]
    end

    subgraph L4["4. Visual Presentation Layer"]
        DM["DisplayEntityManager\n(Dirty-Flag Quaternion Updates, Culling)"]
        HUD["Goggles & Diagnostic HUD\n(ActionBar / Hologram)"]
    end

    subgraph L5["5. Persistence & Delivery Layer"]
        DB["Repository Layer\n(SQLite / PostgreSQL + Async Write-Behind)"]
        RP["ResourcePackService\n(HTTPS URL + SHA-1 + ResourcePackRequest)"]
    end

    L3 --> L2
    L2 --> L1
    L2 --> L4
    L2 --> L5
    L1 --> L5
```

### Prinsip Teknis Wajib
1. **Centralized Tick Scheduler (Dilarang Per-Mesin Task)**:
   * Seluruh plugin hanya menggunakan **satu master scheduler** terpusat (atau paling banyak 2–3 bucket terpisah: *Simulation Tick*, *Animation Interpolation Tick*, *Slow Sensor/Maintenance Tick*).
   * Mesin aktif didaftarkan ke `ActiveMachineIndex` per chunk yang sedang termuat. Mesin yang diam (`RPM == 0`, tidak ada input, tidak ada perubahan) **tidak diproses** pada tick simulasi maupun visual.
2. **Machine Registry & Behavior Pattern**:
   * Setiap tipe mesin didefinisikan melalui `MachineDefinition` (ID, tier, stress impact/capacity, physical collision mode, model visual, default inventory slots) dan dipasangkan dengan implementasi `MachineBehavior` (interface strategi: `onTick`, `onInteract`, `onKineticUpdate`, `onRedstoneChange`).
   * Menambah mesin baru di Phase 2–5 cukup mendaftarkan definisi + behavior baru tanpa memodifikasi inti engine.
3. **Recipe Engine (Data-Driven)**:
   * Seluruh resep pemrosesan (*Milling*, *Pressing*, *Mixing*, *Crushing*, *Bulk Washing/Blasting*, *Sequenced Assembly*) didefinisikan dalam file JSON di `plugins/Cogworks/recipes/`.
   * Di-index ke `HashMap` berdasarkan jenis mesin & material input pada saat startup/reload untuk pencarian `O(1)` tanpa iterasi linear seluruh resep setiap tick.
4. **Chunk Lifecycle Management (Zero Force-Loading)**:
   * Cogworks **tidak pernah** melakukan force-load chunk untuk menjalankan mesin.
   * Saat `ChunkUnloadEvent`: seluruh `Display` dan `Interaction` entity non-persistent di chunk tersebut dibersihkan dari memori/dunia, mesin ditandai *dormant*, dan state kotor di-enqueue ke async writer.
   * Saat `ChunkLoadEvent`: mesin di chunk dimuat dari cache/database, visual direkonstruksi, dan jaringan kinetik lokal dihitung ulang.

---

## 9. Kinetic Network Engine

### A. Exact Rational Arithmetic (Mengatasi Floating-Point Instability)
Pada rancangan lama, penggunaan `float` untuk rasio gir berantai (`* -0.5f`, `* -2.0f`, `/ rel`) berisiko menghasilkan galat presisi (mis. `7.9999995` vs `8.0`) yang dapat memicu *false positive Speed Conflict* pada jaringan besar.

Di v2.0, seluruh rasio kecepatan dan RPM direpresentasikan dengan tipe nilai immutable **`Rational(long numerator, long denominator)`** yang selalu dinormalisasi dengan GCD (`denominator > 0`):
* Shaft ↔ Shaft: `Rational(1, 1)`
* Small Cog ↔ Small Cog (sejajar, ortogonal): `Rational(-1, 1)`
* Large Cog → Small Cog (sejajar, diagonal): `Rational(-2, 1)`
* Small Cog → Large Cog (sejajar, diagonal): `Rational(-1, 2)`
* Large Cog ↔ Large Cog (tegak lurus 90°): `Rational(±1, 1)` berdasarkan kuadran sumbu geometris
* Gearbox (4 port tegak lurus sumbu): `portSign(faceA) * portSign(faceB)` — menjamin sifat simetris & konservatif (`ratio(A→B) * ratio(B→A) == 1`)
* Gearshift (Redstone ON): membalik tanda pada sisi negatif sumbu (`Rational(-1, 1)`)
* Clutch (Redstone ON): menghapus edge transmisi sehingga sisi downstream terputus bersih.

Kecepatan akhir dikonversi ke `double`/`float` **hanya** pada lapisan presentasi visual (kalkulasi sudut rotasi `ItemDisplay`) dan tampilan HUD, dengan batas kecepatan maksimum terkonfigurasi (`±256 RPM`).

### B. Incremental Network Splitting & Merging
* Setiap jaringan memiliki `KineticNetworkId` dan daftar node anggota.
* **Merge**: Saat blok baru menghubungkan 2+ jaringan terpisah, hanya node-node yang terhubung dari blok tersebut (BFS lokal) yang digabung dan dihitung ulang.
* **Split**: Saat blok dihancurkan atau Clutch diaktifkan, hanya sub-jaringan bekas pemilik blok tersebut yang dibelah dan diselesaikan ulang menjadi komponen-komponen terhubung baru.
* Kompleksitas pembaruan menjadi proporsional terhadap ukuran sub-jaringan lokal (`O(V_sub + E_sub)`), bukan jumlah seluruh mesin di server.

### C. Stress Units & Overstress
* `TotalCapacity = sum(|BaseRPM_g| * CapacityMultiplier_g)` untuk semua generator aktif dalam komponen.
* `TotalStress = sum(|SpeedRPM_n| * ImpactMultiplier_n)` untuk semua konsumen dalam komponen.
* Jika `TotalStress > TotalCapacity`:
  * Jaringan masuk status `OVERSTRESSED`.
  * Seluruh node dalam jaringan diset ke `effectiveRpm = 0`, mesin pemroses berhenti aman tanpa kehilangan item di dalamnya, muncul indikator asap ringan berkala, dan Goggles menampilkan: `⚠ OVERSTRESSED (Stress Used / Capacity SU)`.

### D. Speed Conflict Policy (Safe Shutdown, Bukan Auto-Destroy)
> [!IMPORTANT]
> Berbeda dari rancangan lama yang menghancurkan blok otomatis saat terjadi *Speed Conflict*, Cogworks v2.0 **TIDAK menghancurkan mesin secara otomatis**.

**Alasan**: Auto-destroy rawan memicu kehilangan blok di area padat/lava, celah duplikasi item saat lag, serta *griefing* tidak langsung jika seseorang menyambungkan gir bermasalah di perbatasan.

**Mekanisme Safe Diagnosis**:
1. Saat BFS mendeteksi dua jalur mencapai node yang sama dengan `Rational` rasio berbeda (atau dua generator berkunci arah saling melawan), seluruh komponen diset ke status `SPEED_CONFLICT` dengan `effectiveRpm = 0`.
2. Node spesifik tempat konflik terdeteksi ditandai sebagai `conflictOrigin = true`.
3. Visual menampilkan partikel percikan/asap merah pada titik konflik, dan Engineer's Goggles menampilkan diagnosis langsung (mis. `✖ SPEED CONFLICT di [x,y,z]: Jalur A (+16 RPM) bertabrakan dengan Jalur B (-16 RPM)`).
4. Setelah pemain memperbaiki arah/rasio dengan Wrench atau memutus jalur, jaringan langsung aktif kembali secara normal.

### E. Penanganan Jaringan Lintas Chunk (Unloaded Boundary)
* Solver hanya melintasi node yang berada pada **chunk yang sedang loaded**.
* Jika sebuah node memiliki tetangga tersimpan di chunk yang belum dimuat, solver menandai `hasUnloadedBoundary = true` tanpa melakukan force-load.
* Segera setelah chunk tetangga dimuat (`ChunkLoadEvent`), sub-jaringan lokal otomatis direkonsiliasi ulang agar sinkron.

---

## 10. Resource Pack dan Rendering Architecture

### A. Pemisahan Tegas 3 Lapisan Representasi Blok Custom
Karena **Display Entity (`ItemDisplay`/`BlockDisplay`) dan `Interaction` Entity TIDAK memiliki collision fisik** di Minecraft vanilla, setiap blok Cogworks direpresentasikan oleh 3 lapisan terpisah:

| Lapisan | Mekanisme Vanilla/Paper | Tanggung Jawab | Catatan Trade-off |
| :--- | :--- | :--- | :--- |
| **1. Physical Collision** | `BARRIER` untuk mesin penuh (Gearbox, Press, Millstone, Casing, Vault); atau blok non-solid/air untuk komponen sangat ramping jika dipilih tidak memblokir gerak pemain | Menjaga collision pemain/mob, pijakan, dan pathfinding | `BARRIER` adalah kubus penuh 1×1×1. Untuk blok ramping (Shaft/Cogwheel), `BARRIER` memberikan pijakan solid yang aman dan interaksi break/place konsisten, namun hitbox blok terasa 1×1 penuh. Alternatif non-solid untuk Shaft/Belt menggunakan `Interaction` entity murni (tanpa collision fisik) — akan diuji ergonominya pada in-game testing! |
| **2. Interaction & Hitbox** | Event blok (`PlayerInteractEvent`, `BlockBreakEvent`) untuk blok ber-`BARRIER`, ditambah `Interaction` entity (`width`/`height` custom) untuk sub-zona klik (mis. slot Depot, filter Funnel, atau komponen non-solid) | Mendeteksi klik kiri, klik kanan, Wrench, dan filter slot secara akurat | `Interaction` entity juga bersifat non-persistent dan di-spawn/despawn mengikuti chunk lifecycle. |
| **3. Visual & Animasi** | `ItemDisplay` (untuk model JSON custom berputar & bertingkat) dan `BlockDisplay` (untuk blok vanilla pada Contraption atau permukaan cairan) | Merender model 3D, warna status Redstone, dan rotasi halus | Seluruh `ItemDisplay` berstatus `setPersistent(false)`, memakai `view_range` terukur, dan hanya menerima update transformasi ketika `RPM != 0` atau state visual berubah (*dirty flag*). |

### B. `item_model` vs `CustomModelData` & Format Resource Pack
* Untuk target modern **Minecraft 26.x** (dan 1.21.4+), Cogworks menggunakan komponen **`item_model`** (`ItemMeta#setItemModel(NamespacedKey)`) yang merujuk langsung ke `assets/cogworks/items/<id>.json`.
* Sistem legacy `overrides` pada `models/item/` **tidak digunakan** karena sudah deprecated.
* `CustomModelData` tidak dijadikan ketergantungan utama agar tidak bentrok dengan plugin lain di server, tetapi tetap kompatibel bila suatu saat dibutuhkan integrasi pihak ketiga.
* `pack.mcmeta` menggunakan spesifikasi resmi modern **`min_format`** dan **`max_format`** sesuai versi target (tanpa mencampur rentang format lintas versi yang tidak kompatibel).

### C. Quaternion Transformation & Display Interpolation
* Model 3D di Resource Pack selalu dirancang berpusat pada pivot `[8, 8, 8]` dengan sumbu utama `Y`.
* Orientasi ke sumbu `X`, `Y`, atau `Z` dilakukan lewat base quaternion (`rotateZ(-π/2)` untuk X, identitas untuk Y, `rotateX(+π/2)` untuk Z), kemudian dikalikan lokal `rotateY(angleRad)`.
* Update transformasi dikirim tiap `N` tick (mis. `2`–`4` tick) dengan `interpolation_delay = 0` dan `interpolation_duration = N`.
* **Pengaman Arah Slerp**: Perubahan sudut per langkah dijaga ketat di bawah `π` radian (`< 180°`) agar interpolasi quaternion client selalu berputar ke arah yang benar tanpa berbalik tiba-tiba pada RPM tinggi.

### D. Distribusi Resource Pack (HTTPS-First)
* **Jalur Utama (Production & Staging)**:
  1. Task Gradle `:resource-pack:buildPack` memaketkan aset menjadi `cogworks-pack.zip` (reproducible zip) dan menghitung checksum **SHA-1**.
  2. CI/CD atau script deploy mengunggah file `.zip` ke **HTTPS Static Hosting / CDN** (mis. Cloudflare R2, GitHub Releases, atau Nginx HTTPS) dengan URL berversi/ber-hash (agar cache client otomatis diperbarui saat ada versi baru).
  3. Plugin mengirim pack menggunakan Paper/Adventure API resmi: `ResourcePackInfo` + `ResourcePackRequest` (`player.sendResourcePacks(request)`), dengan opsi `required` yang dapat diatur di konfigurasi dan pesan panduan jelas apabila pemain menolak pack.
* **Jalur Opsional (Local Development Only)**:
  * Embedded HTTP server lokal hanya diaktifkan secara opsional pada konfigurasi `dev` ketika pengembang mengetes di `localhost` tanpa koneksi HTTPS eksternal. Pada konfigurasi produksi default, fitur ini **nonaktif (`enabled: false`)**.

---

## 11. Database dan Persistence

### Mengapa Database Relasional (Bukan YAML)
Rancangan lama memakai file YAML per world. Untuk server multiplayer **Gearhaven** yang memiliki ratusan hingga ribuan mesin, inventori mesin, Company, Market Order, dan Research Tree, penyimpanan berbasis file datar berisiko tinggi mengalami *partial write corruption* saat crash dan tidak mendukung transaksi atomik.

### Arsitektur Storage
* **Default Engine**: **SQLite** (`plugins/Cogworks/data/gearhaven.db`, WAL mode aktif) — zero-setup untuk test server dan server skala kecil-menengah.
* **Production Scaling**: Abstraksi **Repository / DAO Pattern** + connection pool (**HikariCP**) + migrasi skema berversi (**SQL Migrations**) memungkinkan perpindahan mulus ke **PostgreSQL** atau **MariaDB** hanya lewat konfigurasi tanpa mengubah logika bisnis.

### Skema Tabel Konseptual
| Tabel | Data Utama yang Disimpan | Catatan Integritas |
| :--- | :--- | :--- |
| `machines` | `machine_id`, `world_uuid`, `x, y, z`, `chunk_x, chunk_z`, `type_id`, `axis`, `owner_uuid`, `company_id`, `state_json`, `updated_at` | Unique index pada `(world_uuid, x, y, z)` + index `(world_uuid, chunk_x, chunk_z)` untuk fast load saat `ChunkLoadEvent`. |
| `machine_inventories` | `machine_id`, `slot_index`, `item_blob` (serialized ItemStack), `amount` | Disimpan terpisah & dimodifikasi secara atomik saat item berubah. |
| `companies` & `company_members` | `company_id`, `name`, `balance_ic`, `reputation`, `member_uuid`, `role` | Mendukung RBAC (`OWNER/ENGINEER/OPERATOR/VISITOR`). |
| `factory_claims` | `claim_id`, `world_uuid`, `chunk_x, chunk_z`, `owner_uuid`, `company_id` | Lookup cepat `O(1)` di memori per chunk untuk proteksi interaksi & ledakan. |
| `player_research` | `subject_uuid` (player/company), `node_id`, `unlocked_at`, `research_points` | Mencegah kehilangan progres riset & mendukung riset bersama Company. |
| `contracts` & `contract_progress` | `contract_id`, `tier`, `requirements_json`, `reward_ic`, `reward_rp`, `expires_at`, `delivered_count` | Transaksi setor barang bersifat idempotent & atomik. |
| `market_orders` | `order_id`, `seller_uuid`, `order_type`, `item_id`, `price_per_unit`, `remaining_qty`, `escrow_ic` | Mencegah duplikasi uang/item saat pembelian bersamaan. |
| `megaproject_progress` | `project_id`, `stage`, `material_id`, `required_qty`, `contributed_qty` + tabel kontributor | Menyimpan progres permanen seluruh server. |
| `audit_logs` | `timestamp`, `actor_uuid`, `action`, `target_id`, `details_json` | Pelacakan forensik untuk investigasi bug/duplikasi/pencurian Company. |

### Alur Baca/Tulis & Crash Recovery
* **Read Path**: Saat chunk dimuat, seluruh mesin pada `(world_uuid, chunk_x, chunk_z)` diambil ke cache memori per-chunk (`ChunkMachineCache`).
* **Write Path**: Perubahan mesin menandai `dirty` dan di-flush secara **asynchronous** dalam batch berkala (mis. tiap 10–30 detik) untuk mencegah I/O blocking di main thread.
* **Transaksi Kritis (Ekonomi, Market, Trade, Contract)**: Dieksekusi dalam transaksi SQL eksplisit (`BEGIN ... COMMIT`) dengan lock in-memory per akun/order agar mustahil terjadi double-spend.
* **Shutdown & Recovery**: Pada `onDisable()`, seluruh dirty cache di-flush secara sinkron sebelum pool ditutup. Karena seluruh `ItemDisplay` & `Interaction` entity bersifat `non-persistent`, startup ulang selalu membersihkan entitas sisa (jika ada) dan membangun ulang visual 100% dari database tanpa duplikasi entitas.

---

## 12. Performance, Security, dan Compatibility

### A. Matriks Kompatibilitas Terverifikasi (Diverifikasi per 25 Desember 2026)

Berdasarkan pengecekan langsung terhadap PaperMC Fill v3 API dan dokumentasi resmi PaperMC & Minecraft:

| Jalur Versi | PaperMC Build | Status Channel | Java Wajib | Format Resource Pack (`pack.mcmeta`) | Rekomendasi Penggunaan |
| :--- | :--- | :---: | :---: | :--- | :--- |
| **Paper `26.3`** | Build `#278` (23 Des 2026) | **STABLE** | **JDK 25** | `pack_format: 97`, `min_format: [97, 0]`, `max_format: [97, 1]` | **Rekomendasi Target Produksi Awal** karena berstatus STABLE penuh. |
| **Paper `26.4.1`** | Build `#90` (24 Des 2026) | **BETA** | **JDK 25** | `pack_format: 104`, `min_format: [104, 0]`, `max_format: [104, 1]` | Target *bleeding-edge* / upgrade segera setelah channel berubah ke STABLE. |
| **Paper `1.21.11`** | Build `#133` (12 Des 2026) | **STABLE** | JDK 21+ | `pack_format: 75`, `min_format: [75, 0]`, `max_format: [75, 0]` | Opsi fallback jika mayoritas pemain masih menggunakan client 1.21.x. |

> [!WARNING]
> **Aturan Kunci Versi (No API/Format Mixing)**: Gearhaven harus mengunci **satu target versi aktif** dalam satu siklus rilis (mis. `26.3` STABLE untuk produksi, atau `26.4.1` setelah naik ke STABLE). Tidak boleh mencampur format `pack.mcmeta` (`97` vs `104`), komponen item legacy (`overrides`), atau API Paper lintas versi dalam satu build.

### B. Asumsi Belum Terbukti & Cara Memverifikasinya
Sesuai prinsip *honest engineering*, hal-hal berikut masih berstatus **asumsi** hingga lolos pengujian aktual:

| Asumsi | Risiko jika Tidak Benar | Metode Verifikasi Terukur |
| :--- | :--- | :--- |
| **1. Kepadatan Display Entity di Client**: Ratusan `ItemDisplay` beranimasi dalam 1 pabrik tetap dapat dimainkan lancar pada PC kelas menengah. | Penurunan FPS drastis di client atau lonjakan packet bandwidth. | Uji sintetik di test server dengan 50, 150, 300, dan 500 mesin berputar dalam jarak pandang 4 chunk sambil mencatat FPS client vanilla & network bytes/sec. |
| **2. Ergonomi `BARRIER` vs `Interaction` pada Komponen Ramping**: Penggunaan `BARRIER` pada Shaft/Cogwheel terasa cukup nyaman saat berjalan di dalam pabrik padat. | Pemain merasa tersangkut pada hitbox kubus penuh saat melintas di dekat shaft/cog. | Playtest langsung dengan 2–4 pemain membangun pabrik rapat; bandingkan feel antara `BARRIER` vs `Interaction` non-solid. |
| **3. Kompatibilitas Shader Client (Iris/Sodium)**: Interpolasi quaternion `ItemDisplay` berjalan mulus tanpa jitter pada client dengan mod performa/shader populer. | Visual gir berkedip atau patah-patah pada pemain pengguna Sodium/Iris. | Uji visual dengan client Vanilla murni + client Vanilla+Sodium/Iris sebelum rilis publik. |
| **4. Packet-Based vs World-Backed Display**: World-backed `ItemDisplay` (`setPersistent(false)`) cukup ringan tanpa perlu PacketEvents di Phase 1–2. | Overhead entity tracking server meningkat saat mesin mencapai ribuan. | Profiling MSPT dengan **Spark** pada beban 500+ mesin aktif; jika tracking entity menjadi bottleneck, migrasi lapisan `DisplayEntityManager` ke packet-based (tanpa mengubah lapisan domain). |

### C. Strategi Optimasi Performa & Batas Terukur
* **No Unverified Claims**: Dokumen ini **tidak** menetapkan klaim FPS/TPS palsu sebelum benchmark dijalankan.
* **Guardrails Arsitektur**:
  * Batas maksimum mesin aktif per chunk (konfigurable, mis. 64 mesin/chunk) dan batas ukuran satu jaringan kinetik (mis. 512 node/network) untuk mencegah server lag akibat pabrik mega dalam 1 chunk.
  * Update interpolasi visual dikelompokkan dan di-throttle berdasarkan jarak pemain (`view_range` + *LOD interval*: mesin jauh dapat diupdate lebih jarang).
  * Rate-limit perubahan Redstone pada Clutch/Gearshift (cooldown mis. 5–10 tick) agar Redstone clock 20 Hz tidak memicu solve graf 20 kali per detik.

### D. Keamanan & Pencegahan Exploit
* **Anti-Duplication**:
  * Seluruh pemindahan item antar Belt/Depot/Funnel/Vault/Trade/Market dilakukan secara *remove-first, commit, then grant* (dengan rollback aman jika gagal) pada main thread untuk inventori world dan transaksi SQL untuk penyimpanan virtual.
  * Validasi `chunk.isLoaded()` pada kedua ujung sebelum transfer item lintas blok.
  * Item custom diberi tag PDC non-forgeable; tidak pernah mengandalkan nama tampilan (*display name*) untuk identifikasi item!
* **Anti-Inventory Desync**: Menutup GUI mesin otomatis jika mesin dihancurkan, pemain menjauh > 8 blok, atau kepemilikan/izin berubah.
* **Anti-Grief & Protection**: Blok Cogworks kebal terhadap dorongan/tarikan Piston vanilla, Enderman pickup, dan ledakan di area terlindungi; event break/interact memverifikasi `OwnershipGuard` pada prioritas yang menghormati plugin proteksi wilayah.

---

## 13. Repository Structure

Identitas **Gearhaven** (Server) dan **Cogworks** (Plugin) dipisahkan secara jelas dalam satu monorepo **`gearhaven/`** dengan package Java standar **`me.rekis.cogworks`**.

```text
gearhaven/                                      # Root monorepo (Server Brand: Gearhaven)
├── .gitignore                                  # Mengabaikan test-server/, build/, world/, logs/, *.db
├── settings.gradle.kts                         # Multi-project Gradle: plugins/cogworks & resource-pack
├── build.gradle.kts                            # Shared build logic & deployTestServer task
├── gradlew / gradlew.bat
├── gradle/
├── plugins/
│   └── cogworks/                               # Core Plugin: Cogworks
│       ├── build.gradle.kts
│       └── src/
│           ├── main/
│           │   ├── java/me/rekis/cogworks/
│           │   │   ├── CogworksPlugin.java     # Bootstrap & lifecycle
│           │   │   ├── api/                    # Public internal interfaces & events
│           │   │   ├── core/                   # Config, Items, MachineRegistry, Scheduler
│           │   │   ├── kinetic/                # Rational, KineticNode, KineticNetworkSolver
│           │   │   ├── machine/                # MachineBehavior impls (Millstone, Press, Belt...)
│           │   │   ├── recipe/                 # Data-driven RecipeEngine & loaders
│           │   │   ├── progression/            # ResearchTree, Tiers, Blueprints
│           │   │   ├── economy/                # Company, Market, Contracts, Megaproject
│           │   │   ├── security/               # OwnershipGuard, Claims, AuditLog
│           │   │   ├── render/                 # DisplayEntityManager, Interpolation, Goggles HUD
│           │   │   ├── interaction/            # Hitbox/Interaction router & Listeners
│           │   │   ├── persistence/            # SQLite/PostgreSQL Repositories & Migrations
│           │   │   ├── resourcepack/           # ResourcePackService (HTTPS + optional dev HTTP)
│           │   │   └── command/                # /cogworks, /company, /market, /research
│           │   └── resources/
│           │       ├── plugin.yml
│           │       ├── config.yml
│           │       ├── db/migrations/          # Skema SQL berversi (V1__init.sql, dst.)
│           │       └── recipes/                # Resep JSON default
│           └── test/
│               └── java/me/rekis/cogworks/     # Unit & Integration tests (JUnit 5)
├── resource-pack/                              # Sumber Vanilla Resource Pack
│   ├── build.gradle.kts                        # Reproducible zip + SHA-1 generator
│   └── src/main/pack/
│       ├── pack.mcmeta
│       └── assets/cogworks/
│           ├── items/                          # Definisi modern item_model
│           ├── models/                         # Model 3D JSON orisinal
│           ├── textures/                       # Tekstur pixel-art 16x16 orisinal
│           └── sounds/                         # Efek suara mekanik orisinal + sounds.json
├── server-config/                              # Template konfigurasi server (MASUK GIT — tanpa runtime data!)
│   ├── server.properties.template
│   ├── config/
│   │   ├── paper-global.yml
│   │   └── paper-world-defaults.yml
│   └── plugins/
│       └── Cogworks/config.yml.template
├── scripts/                                    # Development, build & deployment automation
│   ├── setup-test-server.ps1                   # Unduh PaperMC & salin server-config ke test-server/
│   ├── run-test-server.ps1                     # Build plugin + pack, deploy ke test-server/, jalankan
│   ├── generate-assets.py                      # Generator/validator aset awal resource pack
│   └── publish-pack.ps1                        # Build & unggah cogworks-pack.zip ke HTTPS hosting
├── docs/                                       # Dokumentasi proyek & desain
│   ├── BLUEPRINT.md                            # Dokumen arsitektur ini (Single Source of Truth)
│   ├── RECIPES.md                              # Katalog resep & balancing
│   └── BENCHMARKS.md                           # Catatan hasil uji performa aktual
├── .github/
│   └── workflows/
│       └── ci.yml                              # Build, Unit Tests, Pack Validation & Artifact Release
└── test-server/                                # [GIT-IGNORED] Server uji lokal (paper.jar, world/, logs/)
```

> [!IMPORTANT]
> **Pemisahan Config vs Runtime Data**: Folder `server-config/` hanya berisi template konfigurasi yang bersih dan di-track oleh Git. Folder `test-server/` (termasuk `world/`, `playerdata/`, `logs/`, `*.db`, dan `paper.jar`) **wajib di-gitignore** agar repository selalu bersih dan aman.

---

## 14. Development Roadmap

Roadmap disusun berdasarkan prinsip **Playable Early**, **Incremental Delivery**, dan **Test-Driven Development**.

### Evaluasi Struktur Fase & Penyesuaian Teknis
Urutan 6 fase dari **Foundation → Mechanical MVP → Automation & Production → Industrial Multiplayer → Advanced Engineering → Experimental Expansion** sudah sangat kuat dan tepat secara produk maupun teknis. Satu catatan penting agar tidak terjadi *rewrite* di Phase 3:
* Pada **Phase 1**, tabel `machines` di SQLite sudah menyertakan kolom `owner_uuid` dan `company_id` (nullable), serta seluruh interaksi blok sudah melewati antarmuka `OwnershipGuard` (meskipun pada Phase 1 implementasinya masih sederhana: owner-check dasar). Dengan begitu, saat sistem Company & RBAC penuh masuk di Phase 3, tidak perlu migrasi ulang mesin yang sudah dibangun pemain!

### Rincian Setiap Fase

#### Phase 0: Foundation
* Restrukturisasi monorepo `gearhaven/` dengan package `me.rekis.cogworks` dan penguncian target versi PaperMC STABLE + Java 25 + format Resource Pack yang terverifikasi.
* Setup Gradle multi-project (`plugins/cogworks` + `resource-pack`), CI workflow dasar, skema migrasi SQLite `V1`, `MachineRegistry`, `CentralizedScheduler`, `ResourcePackService` (HTTPS URL + dev fallback), dan environment `test-server/`.

#### Phase 1: Mechanical MVP
* **Kinetic Engine**: `Rational` exact math, `KineticNetworkSolver`, Stress Units & Overstress, Safe Speed Conflict diagnosis, incremental split/merge, dan chunk unload/load handling.
* **Komponen & Mesin**: Hand Crank, Water Wheel, Large Water Wheel, Shaft, Cogwheel, Large Cogwheel, Gearbox, Vertical Gearbox, Clutch, Gearshift, Wrench, Engineer's Goggles HUD.
* **Mesin Pemroses Pertama**: **Millstone** (Ore → Processed Ore, Wheat → Flour, Cobble → Gravel) dan **Mechanical Press** (+ **Depot** sederhana) untuk memproduksi **Iron/Copper Sheet**.
* **Persistence & Ownership Dasar**: Simpan/muat mesin & kepemilikan di SQLite, selamat dari server restart & chunk reload.
* *Target*: Pemain bisa join client vanilla, membangun drivetrain nyata, dan memproses ore menjadi sheet.

#### Phase 2: Automation & Production
* **Item Logistics**: **Mechanical Belt**, **Depot** (penuh), **Chute**, **Andesite Funnel & Tunnel**.
* **Processing & Recipe Engine**: Data-driven JSON `RecipeEngine`, **Encased Fan** (Bulk Washing/Smoking/Blasting), **Mechanical Drill** & **Mechanical Saw** stasioner, serta lini produksi penuh Tier 1–2.
* **Early Economy & Contracts**: Mata uang **Industrial Credits (IC)** dan **Basic Industrial Contracts** agar output pabrik otomatis langsung memiliki tujuan ekonomi.
* *Target*: Pemain dapat membangun lini pabrik otomatis dari bahan mentah sampai produk kontrak.

#### Phase 3: Industrial Multiplayer
* **Technology Progression**: **Research Tree** (GUI + konsumsi Research Data Pack & Research Points) dan 3 jalur spesialisasi (Mechanical, Electrical, Logistics).
* **Tier 3 Brass & Electronics**: **Basin**, **Mechanical Mixer**, **Blaze Burner**, **Brass**, **Electron Tube**, **Rotation Speed Controller**, **Brass Funnel/Filter**, **Item Vault**, **Crushing Wheels**, **Mechanical Crafter**.
* **Multiplayer Core**: **Company System**, **Factory Claims & RBAC Permissions**, **Shared Storage + Audit Log**, **Player Trading & B2B Contracts**, **Global Market**, **Production Leaderboard**, dan **Megaproject Tahap 1**.
* *Target*: Ekosistem multiplayer penuh di mana 4+ teman dapat berspesialisasi dan berkolaborasi membangun pabrik.

#### Phase 4: Advanced Engineering
* **Fluid Mechanics**: **Fluid Pipe**, **Mechanical Pump**, **Fluid Tank Multiblock**, **Spout**, **Item Drain**.
* **High-Power Industry**: **Windmill Bearing + Sails** dan **Steam Engine + Boiler Multiblock**, serta **Machine Upgrade Modules**.
* **Advanced Automation & Logistics**: **Deployer** (action-handler terkontrol), **Mechanical Arm**, **Packager**, **Cardboard Package**, **Chain Conveyor**, **Package Frogport**, dan **Factory Gauge**.
* **Basic Contraptions**: **Mechanical Bearing**, **Mechanical Piston / Mechanical Door**, **Rope & Elevator Pulley** (snap-to-grid saat berhenti).

#### Phase 5: Experimental Expansion
* **Moving Contraptions Kompleks**: Moving Drill / Harvester Rig dengan batas ukuran & keamanan chunk.
* **Railway & Cargo Transportation**: Jaringan stasiun, rel berbasis graf rute, visual kereta `BlockDisplay` + kursi penumpang, dan simulasi transportasi kargo virtual lintas chunk antar pabrik/stasiun.

---

## 15. Testing Strategy

Pengujian dilakukan di 8 lapisan agar kualitas mekanik, data, dan stabilitas server terjaga di setiap fase:

| Kategori Uji | Alat & Pendekatan | Cakupan Pengujian Utama |
| :--- | :--- | :--- |
| **1. Unit Testing** | JUnit 5 (`./gradlew test`) — dijalankan otomatis di setiap build & CI | `Rational` arithmetic (anti-drift), seluruh aturan meshing gir, Gearbox/Clutch/Gearshift, Overstress, Speed Conflict (tanpa auto-destroy), split/merge graf, Recipe lookup, perhitungan pajak/escrow ekonomi. |
| **2. Integration Testing** | SQLite in-memory/temp DB + Paper test harness / MockBukkit | Migrasi SQL, save/load mesin & inventori, `ChunkUnloadEvent`/`ChunkLoadEvent` lifecycle, `OwnershipGuard` & RBAC Company, transaksi atomik Market & Contract. |
| **3. In-Game Functional Testing** | `test-server/` lokal dengan client Minecraft Vanilla | Pemasangan/pembongkaran blok, orientasi sumbu, animasi putar halus, Wrench, Goggles HUD, Millstone, Press, Belt, dan alur resep dari bahan mentah ke produk akhir. |
| **4. Multiplayer Testing** | Minimal 2–4 client simultan di test server | Visibilitas animasi sinkron antar pemain, pengujian batas izin (`OWNER` vs `ENGINEER` vs `OPERATOR` vs `VISITOR`), trade serentak, dan interaksi 2 pemain pada mesin/Vault yang sama. |
| **5. Persistence & Crash Testing** | Uji restart normal, `kill` paksa proses server, dan unload/reload chunk jarak jauh | Memastikan nol kehilangan mesin/item, nol duplikasi `ItemDisplay`/`Interaction` entity (orphan cleanup), dan jaringan kinetik aktif kembali secara konsisten. |
| **6. Resource Pack Testing** | Client Vanilla bersih (cache dibersihkan) | Uji unduh otomatis via URL HTTPS + verifikasi SHA-1, cek nol missing texture (hitam-ungu), tampilan item di inventory/tangan/dunia, serta perilaku fallback jika pemain menolak resource pack. |
| **7. Performance Benchmarking** | **Spark Profiler** + command load generator khusus dev (`/cogworks bench spawn <n>`) | Mengukur MSPT server, alokasi memori, waktu eksekusi `KineticNetworkSolver`, dan jumlah paket entity pada skenario 50, 150, 300, dan 500 mesin aktif; hasil dicatat di `docs/BENCHMARKS.md`. |
| **8. Security & Exploit Testing** | Checklist skenario serangan (red-team internal) | Percobaan duplikasi item (break sambil membuka GUI, klik cepat bersamaan, transfer tepat saat chunk unload), spam Redstone clock pada Clutch/Gearshift, piston push/TNT pada mesin, hopper pencuri milik non-anggota, dan koneksi gir konflik ke pabrik orang lain. |

---

## 16. MVP Acceptance Criteria (Kriteria Kelulusan Phase 1)

Phase 1 (**Mechanical MVP**) dinyatakan **SELESAI** dan siap masuk ke Phase 2 **hanya jika** seluruh kriteria biner berikut terpenuhi:

1. **Build & Unit Tests**: `./gradlew check` (kompilasi + seluruh unit test `Rational`, `KineticNetworkSolver`, dan repository SQLite) lulus **100%** tanpa error.
2. **Vanilla Client Join & Resource Pack**: Pemain dengan Minecraft Java Edition Vanilla (tanpa mod) dapat join server, otomatis menerima Resource Pack melalui URL HTTPS (atau dev server pada pengujian lokal), dan seluruh item/blok Phase 1 tampil tanpa *missing texture*.
3. **Core Kinetics End-to-End**: Pemain dapat membangun rantai `Water Wheel → Shaft → Large Cogwheel → Small Cogwheel (2× RPM) → Gearbox → Clutch/Gearshift → Millstone & Mechanical Press`, melihat seluruh rotor berputar sinkron sesuai arah & kecepatan.
4. **Functional Processing**:
   * **Millstone** yang berputar mampu menggiling Iron Ore / Wheat / Cobblestone menjadi output resep yang valid.
   * **Mechanical Press** di atas Depot mampu menekan Iron Ingot / Copper Ingot menjadi Iron Sheet / Copper Sheet.
5. **Overstress & Safe Speed Conflict**:
   * Membebani jaringan melebihi kapasitas SU menghentikan jaringan secara aman (`OVERSTRESSED`), menampilkan peringatan di Engineer's Goggles, dan pulih otomatis saat daya ditambah.
   * Membuat loop gir berkonflik menghentikan jaringan (`SPEED_CONFLICT`) + menampilkan diagnosis **tanpa menghancurkan blok pemain**.
6. **Persistence & Chunk Lifecycle**: Setelah server dimatikan paksa/normal dan dinyalakan ulang, serta setelah pemain pergi menjauh hingga chunk unload lalu kembali, seluruh mesin, sumbu, inventori, dan kepemilikan utuh tanpa entitas visual ganda.
7. **Ownership Guard Dasar**: Pemain B (non-owner) tidak dapat membongkar, memutar dengan Wrench, atau mencuri dari mesin milik Pemain A.
8. **Baseline Benchmark Tercatat**: Pengujian Spark dengan minimal 100 blok kinetik berputar telah dijalankan dan metrik MSPT aktual dicatat di `docs/BENCHMARKS.md` sebagai acuan optimasi fase berikutnya.

---

## 17. Technical Risks dan Mitigation

| Risiko Teknis | Probabilitas | Dampak | Strategi Mitigasi |
| :--- | :---: | :---: | :--- |
| **1. Client FPS Drop pada Pabrik Padat** (terlalu banyak `ItemDisplay` & model poligon tinggi) | Tinggi | Tinggi | Desain model JSON low-element; `view_range` konservatif; tidak mengirim update saat `RPM == 0`; batas mesin per chunk; opsi LOD jarak jauh dan migrasi ke packet-based display bila hasil benchmark memerlukannya. |
| **2. Konflik Collision vs Estetika (`BARRIER` 1×1 pada Shaft/Cog)** | Sedang | Sedang | Pisahkan lapisan Collision & Interaction dari awal sehingga strategi blok ramping dapat diuji dan diubah per tipe blok tanpa merombak sistem visual maupun kinetik. |
| **3. Perubahan API pada Paper 26.x / Minecraft Update** | Sedang | Tinggi | Kunci rilis produksi pada channel **STABLE** (`26.3`); isolasi seluruh pemanggilan Paper API pada lapisan Adapter sehingga domain inti (Kinetic, Recipe, Economy) tidak terdampak langsung. |
| **4. Jaringan Kinetik Lintas Chunk Terpotong Saat Unload** | Tinggi | Sedang | Larangan mutlak *force-load chunk*; gunakan status `hasUnloadedBoundary` dan rekonsiliasi otomatis saat `ChunkLoadEvent`; edukasi pemain via panduan desain pabrik agar generator utama ditempatkan dekat konsumennya. |
| **5. Exploit Duplikasi Item pada Transfer / Market / Crash** | Sedang | Kritis | Gunakan transaksi SQL atomik untuk storage/ekonomi, pola *remove-before-grant*, validasi chunk loaded, penutupan GUI saat mesin pecah, serta `audit_logs` untuk deteksi cepat. |
| **6. Lag Server dari Redstone Clock pada Clutch/Gearshift** | Sedang | Sedang | Terapkan cooldown/debounce perubahan state Redstone per blok dan batas ukuran sub-jaringan agar tidak terjadi spam BFS graf setiap tick. |
| **7. Kompleksitas Moving Contraptions & Trains di Vanilla** | Tinggi | Sedang | Ditempatkan ketat pada Phase 4–5 sebagai fitur terbatas/eksperimental dengan desain alternatif realistis (snap-to-grid saat berhenti & virtual schedule cargo untuk kereta), sehingga tidak pernah menghambat peluncuran inti server Gearhaven. |
