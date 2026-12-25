package me.rekis.cogworks.core;

import me.rekis.cogworks.kinetic.KineticBlockType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.EquippableComponent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Registry and factory for Cogworks custom items using modern Minecraft 26.3 item_model components.
 * All item names match official Create Mod (by simibubi & The Create Team) exact names.
 */
public final class CogworksItems {

    public static final String NAMESPACE = "cogworks";

    // --- Materials, Ores, Alloys, Nuggets & Sheets (Exact Create Mod Names) ---
    public static final String ID_ANDESITE_ALLOY = "andesite_alloy";
    public static final String ID_RAW_ZINC = "raw_zinc";
    public static final String ID_ZINC_INGOT = "zinc_ingot";
    public static final String ID_ZINC_NUGGET = "zinc_nugget";
    public static final String ID_BRASS_INGOT = "brass_ingot";
    public static final String ID_BRASS_NUGGET = "brass_nugget";
    public static final String ID_COPPER_NUGGET = "copper_nugget";

    public static final String ID_CRUSHED_RAW_IRON = "crushed_raw_iron";
    public static final String ID_CRUSHED_RAW_COPPER = "crushed_raw_copper";
    public static final String ID_CRUSHED_RAW_GOLD = "crushed_raw_gold";
    public static final String ID_CRUSHED_RAW_ZINC = "crushed_raw_zinc";

    public static final String ID_IRON_SHEET = "iron_sheet";
    public static final String ID_COPPER_SHEET = "copper_sheet";
    public static final String ID_GOLDEN_SHEET = "golden_sheet";
    public static final String ID_BRASS_SHEET = "brass_sheet";
    public static final String ID_STURDY_SHEET = "sturdy_sheet";

    public static final String ID_WHEAT_FLOUR = "wheat_flour";
    public static final String ID_DOUGH = "dough";
    public static final String ID_CINDER_FLOUR = "cinder_flour";
    public static final String ID_POWDERED_OBSIDIAN = "powdered_obsidian";
    public static final String ID_ROSE_QUARTZ = "rose_quartz";
    public static final String ID_POLISHED_ROSE_QUARTZ = "polished_rose_quartz";
    public static final String ID_ELECTRON_TUBE = "electron_tube";
    public static final String ID_PRECISION_MECHANISM = "precision_mechanism";
    public static final String ID_PROPELLER = "propeller";
    public static final String ID_WHISK = "whisk";
    public static final String ID_BRASS_HAND = "brass_hand";
    public static final String ID_BLAZE_CAKE = "blaze_cake";
    public static final String ID_EXPERIENCE_NUGGET = "experience_nugget";
    public static final String ID_PULP = "pulp";
    public static final String ID_CARDBOARD = "cardboard";
    public static final String ID_BUILDERS_TEA = "builders_tea";

    // --- Tools, Gear & Utility Equipment (Exact Create Mod Names) ---
    public static final String ID_WRENCH = "wrench";
    public static final String ID_ENGINEERS_GOGGLES = "engineers_goggles";
    public static final String ID_SAND_PAPER = "sand_paper";
    public static final String ID_RED_SAND_PAPER = "red_sand_paper";
    public static final String ID_SUPER_GLUE = "super_glue";
    public static final String ID_COPPER_DIVING_HELMET = "copper_diving_helmet";
    public static final String ID_COPPER_BACKTANK = "copper_backtank";
    public static final String ID_COPPER_DIVING_BOOTS = "copper_diving_boots";
    public static final String ID_EXTENDO_GRIP = "extendo_grip";
    public static final String ID_POTATO_CANNON = "potato_cannon";
    public static final String ID_SCHEMATIC_AND_QUILL = "schematic_and_quill";
    public static final String ID_EMPTY_SCHEMATIC = "empty_schematic";
    public static final String ID_SCHEDULE = "schedule";

    // Legacy ID aliases so existing SQLite inventories & commands remain backwards-compatible
    private static final Map<String, String> LEGACY_ALIASES = Map.of(
            "processed_iron", ID_CRUSHED_RAW_IRON,
            "processed_copper", ID_CRUSHED_RAW_COPPER,
            "gold_sheet", ID_GOLDEN_SHEET
    );

    private final Plugin plugin;
    private final NamespacedKey itemIdKey;
    private final NamespacedKey extendoReachKey;
    private final Map<String, ItemDefinition> definitions = new LinkedHashMap<>();

    public record ItemDefinition(
            String id,
            String displayName,
            NamedTextColor color,
            Material baseMaterial,
            List<String> lore,
            KineticBlockType blockType,
            EquipmentSlot equipSlot
    ) {}

    public CogworksItems(Plugin plugin) {
        this.plugin = plugin;
        this.itemIdKey = new NamespacedKey(plugin, "item_id");
        this.extendoReachKey = new NamespacedKey(plugin, "extendo_reach");
        registerDefaults();
    }

    private void registerDefaults() {
        // === 1. Materials, Ingots, Nuggets & Ores ===
        registerItem(ID_ANDESITE_ALLOY, "Andesite Alloy", NamedTextColor.GRAY, Material.IRON_INGOT,
                List.of("Paduan dasar untuk seluruh komponen kinetik Tier 1."));
        registerItem(ID_RAW_ZINC, "Raw Zinc", NamedTextColor.AQUA, Material.RAW_IRON,
                List.of("Bijih seng mentah — lebur menjadi Zinc Ingot atau giling di Millstone."));
        registerItem(ID_ZINC_INGOT, "Zinc Ingot", NamedTextColor.AQUA, Material.IRON_INGOT,
                List.of("Logam seng untuk membuat Brass Ingot & paduan industri."));
        registerItem(ID_ZINC_NUGGET, "Zinc Nugget", NamedTextColor.AQUA, Material.IRON_NUGGET,
                List.of("1/9 Zinc Ingot — dapat dipakai untuk craft Andesite Alloy."));
        registerItem(ID_BRASS_INGOT, "Brass Ingot", NamedTextColor.GOLD, Material.GOLD_INGOT,
                List.of("Paduan Copper + Zinc untuk mesin otomatisasi Tier Brass."));
        registerItem(ID_BRASS_NUGGET, "Brass Nugget", NamedTextColor.GOLD, Material.GOLD_NUGGET,
                List.of("1/9 Brass Ingot."));
        registerItem(ID_COPPER_NUGGET, "Copper Nugget", NamedTextColor.GOLD, Material.IRON_NUGGET,
                List.of("1/9 Copper Ingot."));

        // Crushed Raw Ores
        registerItem(ID_CRUSHED_RAW_IRON, "Crushed Raw Iron", NamedTextColor.WHITE, Material.RAW_IRON,
                List.of("Hasil gilingan Millstone / Crushing Wheel — lebur jadi Iron Ingot."));
        registerItem(ID_CRUSHED_RAW_COPPER, "Crushed Raw Copper", NamedTextColor.GOLD, Material.RAW_COPPER,
                List.of("Hasil gilingan Millstone / Crushing Wheel — lebur jadi Copper Ingot."));
        registerItem(ID_CRUSHED_RAW_GOLD, "Crushed Raw Gold", NamedTextColor.YELLOW, Material.RAW_GOLD,
                List.of("Hasil gilingan Millstone / Crushing Wheel — lebur jadi Gold Ingot."));
        registerItem(ID_CRUSHED_RAW_ZINC, "Crushed Raw Zinc", NamedTextColor.AQUA, Material.RAW_IRON,
                List.of("Hasil gilingan Millstone / Crushing Wheel — lebur jadi Zinc Ingot."));

        // Sheets (Mechanical Press outputs)
        registerItem(ID_IRON_SHEET, "Iron Sheet", NamedTextColor.WHITE, Material.PAPER,
                List.of("Pelat besi hasil Mechanical Press untuk mesin & Propeller/Whisk."));
        registerItem(ID_COPPER_SHEET, "Copper Sheet", NamedTextColor.GOLD, Material.PAPER,
                List.of("Pelat tembaga hasil Mechanical Press untuk Fluid Pipe & Backtank."));
        registerItem(ID_GOLDEN_SHEET, "Golden Sheet", NamedTextColor.YELLOW, Material.PAPER,
                List.of("Pelat emas hasil Mechanical Press untuk Precision Mechanism & Goggles."));
        registerItem(ID_BRASS_SHEET, "Brass Sheet", NamedTextColor.GOLD, Material.PAPER,
                List.of("Pelat kuningan hasil Mechanical Press untuk komponen Brass Tier."));
        registerItem(ID_STURDY_SHEET, "Sturdy Sheet", NamedTextColor.DARK_PURPLE, Material.PAPER,
                List.of("Pelat obsidian tahan banting untuk Train Track & Railway Casing."));

        // Specialty & Crafting Components
        registerItem(ID_WHEAT_FLOUR, "Wheat Flour", NamedTextColor.WHITE, Material.SUGAR,
                List.of("Tepung gandum hasil Millstone — campur air jadi Dough atau panggang jadi Bread."));
        registerItem(ID_DOUGH, "Dough", NamedTextColor.YELLOW, Material.SLIME_BALL,
                List.of("Adonan roti — bakar di Furnace untuk mendapatkan Bread."));
        registerItem(ID_CINDER_FLOUR, "Cinder Flour", NamedTextColor.RED, Material.REDSTONE,
                List.of("Bubuk Netherrack hasil Crushing — bahan utama Blaze Cake."));
        registerItem(ID_POWDERED_OBSIDIAN, "Powdered Obsidian", NamedTextColor.DARK_PURPLE, Material.GUNPOWDER,
                List.of("Serbuk Obsidian hasil Crushing — tekan dengan Press menjadi Sturdy Sheet."));
        registerItem(ID_ROSE_QUARTZ, "Rose Quartz", NamedTextColor.LIGHT_PURPLE, Material.QUARTZ,
                List.of("Kristal kuarsa merah — gosok dengan Sand Paper menjadi Polished Rose Quartz."));
        registerItem(ID_POLISHED_ROSE_QUARTZ, "Polished Rose Quartz", NamedTextColor.LIGHT_PURPLE, Material.AMETHYST_SHARD,
                List.of("Rose Quartz terpoles — bahan utama Electron Tube."));
        registerItem(ID_ELECTRON_TUBE, "Electron Tube", NamedTextColor.RED, Material.BLAZE_POWDER,
                List.of("Tabung vakum elektronik untuk mesin pintar Brass Tier."));
        registerItem(ID_PRECISION_MECHANISM, "Precision Mechanism", NamedTextColor.GOLD, Material.CLOCK,
                List.of("Mekanisme presisi tinggi untuk Rotation Speed Controller & Mechanical Arm."));
        registerItem(ID_PROPELLER, "Propeller", NamedTextColor.GRAY, Material.PAPER,
                List.of("Baling-baling besi untuk membuat Encased Fan."));
        registerItem(ID_WHISK, "Whisk", NamedTextColor.GRAY, Material.PAPER,
                List.of("Pengaduk besi untuk membuat Mechanical Mixer."));
        registerItem(ID_BRASS_HAND, "Brass Hand", NamedTextColor.GOLD, Material.PAPER,
                List.of("Tangan mekanik kuningan untuk Deployer & Extendo Grip."));
        registerItem(ID_BLAZE_CAKE, "Blaze Cake", NamedTextColor.GOLD, Material.PUMPKIN_PIE,
                List.of("Bahan bakar super panas untuk Blaze Burner (Superheated!)."));
        registerItem(ID_EXPERIENCE_NUGGET, "Nugget of Experience", NamedTextColor.GREEN, Material.GOLD_NUGGET,
                List.of("Klik kanan untuk menyerap +5 XP."));
        registerItem(ID_PULP, "Pulp", NamedTextColor.WHITE, Material.CLAY_BALL,
                List.of("Serat kertas hasil gilingan — tekan jadi Cardboard."));
        registerItem(ID_CARDBOARD, "Cardboard", NamedTextColor.GOLD, Material.PAPER,
                List.of("Lembaran kardus industri untuk logistik & Package Frogport."));
        registerItem(ID_BUILDERS_TEA, "Builder's Tea", NamedTextColor.GOLD, Material.HONEY_BOTTLE,
                List.of("Klik kanan untuk meminum: efek Haste I selama 60 detik!"));

        // === 2. Tools & Equipment ===
        registerItem(ID_WRENCH, "Wrench", NamedTextColor.GOLD, Material.BLAZE_ROD,
                List.of("Klik kanan: Putar sumbu / atur RPM", "Shift + Klik kanan: Bongkar cepat blok Cogworks"));
        register(new ItemDefinition(
                ID_ENGINEERS_GOGGLES, "Engineer's Goggles", NamedTextColor.GOLD, Material.PAPER,
                List.of("Pakai di slot helm untuk melihat RPM, SU, dan diagnosis konflik."), null, EquipmentSlot.HEAD
        ));
        registerItem(ID_SAND_PAPER, "Sand Paper", NamedTextColor.YELLOW, Material.PAPER,
                List.of("Pegang Rose Quartz di offhand lalu Klik Kanan untuk memoles."));
        registerItem(ID_RED_SAND_PAPER, "Red Sand Paper", NamedTextColor.RED, Material.PAPER,
                List.of("Varian pasir merah — pegang Rose Quartz di offhand lalu Klik Kanan untuk memoles."));
        registerItem(ID_SUPER_GLUE, "Super Glue", NamedTextColor.GREEN, Material.SLIME_BALL,
                List.of("Perekat struktur untuk merakit Contraption."));
        register(new ItemDefinition(
                ID_COPPER_DIVING_HELMET, "Copper Diving Helmet", NamedTextColor.GOLD, Material.PAPER,
                List.of("Helm selam tembaga — pasangkan dengan Copper Backtank di dalam air."), null, EquipmentSlot.HEAD
        ));
        register(new ItemDefinition(
                ID_COPPER_BACKTANK, "Copper Backtank", NamedTextColor.GOLD, Material.PAPER,
                List.of("Tangki udara punggung — memberi Water Breathing saat menyelam."), null, EquipmentSlot.CHEST
        ));
        register(new ItemDefinition(
                ID_COPPER_DIVING_BOOTS, "Copper Diving Boots", NamedTextColor.GOLD, Material.PAPER,
                List.of("Sepatu selam pemberat tembaga untuk eksplorasi bawah air."), null, EquipmentSlot.FEET
        ));
        registerItem(ID_EXTENDO_GRIP, "Extendo Grip", NamedTextColor.GOLD, Material.STICK,
                List.of("Menambah jangkauan interaksi blok (+3 blok) saat dipegang!"));
        registerItem(ID_POTATO_CANNON, "Potato Cannon", NamedTextColor.GOLD, Material.CROSSBOW,
                List.of("Klik kanan untuk menembakkan Potato / Baked Potato dari inventory!"));
        registerItem(ID_SCHEMATIC_AND_QUILL, "Schematic and Quill", NamedTextColor.AQUA, Material.FEATHER,
                List.of("Alat cetak biru untuk mencatat desain pabrik."));
        registerItem(ID_EMPTY_SCHEMATIC, "Empty Schematic", NamedTextColor.GRAY, Material.PAPER,
                List.of("Kertas cetak biru kosong."));
        registerItem(ID_SCHEDULE, "Train Schedule", NamedTextColor.YELLOW, Material.PAPER,
                List.of("Jadwal rute perjalanan otomatis untuk sistem kereta."));

        // === 3. Generators ===
        registerBlock(KineticBlockType.HAND_CRANK, NamedTextColor.YELLOW, Material.OAK_FENCE,
                List.of("Generator Manual: 32 RPM | 256 SU", "Klik kanan untuk memutar, Shift+Klik untuk balik arah"));
        registerBlock(KineticBlockType.WATER_WHEEL, NamedTextColor.AQUA, Material.OAK_LOG,
                List.of("Generator Air: 8 RPM | 256 SU", "Alirkan air di samping atau saluran 3x1 untuk berputar"));
        registerBlock(KineticBlockType.LARGE_WATER_WHEEL, NamedTextColor.AQUA, Material.DARK_OAK_LOG,
                List.of("Generator Air Besar: 4 RPM | 512 SU", "Torsi tinggi untuk mesin berbeban berat"));
        registerBlock(KineticBlockType.WINDMILL_BEARING, NamedTextColor.WHITE, Material.OAK_PLANKS,
                List.of("Generator Angin: 8 RPM | 512+ SU", "Pasang Windmill Sail di sekelilingnya untuk kapasitas ekstra"));
        registerBlock(KineticBlockType.STEAM_ENGINE, NamedTextColor.GOLD, Material.COPPER_BLOCK,
                List.of("Generator Uap: 64 RPM | 2048–4096 SU", "Pasang di atas Fluid Tank + Blaze Burner aktif"));
        registerBlock(KineticBlockType.CREATIVE_MOTOR, NamedTextColor.LIGHT_PURPLE, Material.PURPLE_CONCRETE,
                List.of("Generator Creative: 32 RPM (atur RPM dengan Wrench)", "Kapasitas Stress sangat besar"));

        // === 4. Kinetic Transmission & Control ===
        registerBlock(KineticBlockType.SHAFT, NamedTextColor.WHITE, Material.IRON_BARS,
                List.of("Transmisi lurus (RPM & arah sama)"));
        registerBlock(KineticBlockType.COGWHEEL, NamedTextColor.YELLOW, Material.OAK_SLAB,
                List.of("Roda gigi kecil: membalik arah saat bersisian", "Rasio 2:1 saat diagonal dengan Large Cogwheel"));
        registerBlock(KineticBlockType.LARGE_COGWHEEL, NamedTextColor.GOLD, Material.DARK_OAK_SLAB,
                List.of("Roda gigi besar: rasio 2:1 dengan Cogwheel kecil", "Ganti sumbu 90° sesama Large Cogwheel"));
        registerBlock(KineticBlockType.GEARBOX, NamedTextColor.GRAY, Material.OAK_PLANKS,
                List.of("Membelokkan rotasi 90° secara horizontal (4 arah)"));
        registerBlock(KineticBlockType.VERTICAL_GEARBOX, NamedTextColor.GRAY, Material.SPRUCE_PLANKS,
                List.of("Membelokkan rotasi 90° secara vertikal"));
        registerBlock(KineticBlockType.CLUTCH, NamedTextColor.RED, Material.REDSTONE_LAMP,
                List.of("Memutus transmisi rotasi saat diberi sinyal Redstone"));
        registerBlock(KineticBlockType.GEARSHIFT, NamedTextColor.RED, Material.OBSERVER,
                List.of("Membalik arah rotasi saat diberi sinyal Redstone"));
        registerBlock(KineticBlockType.ENCASED_CHAIN_DRIVE, NamedTextColor.GRAY, Material.STONE_BRICKS,
                List.of("Meneruskan rotasi sejajar antar Encased Chain Drive bersebelahan"));
        registerBlock(KineticBlockType.ADJUSTABLE_CHAIN_GEARSHIFT, NamedTextColor.GOLD, Material.CHISELED_STONE_BRICKS,
                List.of("Chain Drive yang menggandakan RPM (2x) saat diberi Redstone"));
        registerBlock(KineticBlockType.ROTATION_SPEED_CONTROLLER, NamedTextColor.GOLD, Material.GOLD_BLOCK,
                List.of("Pasang Large Cogwheel di atasnya — klik Wrench untuk atur pengali RPM"));
        registerBlock(KineticBlockType.SPEEDOMETER, NamedTextColor.AQUA, Material.COMPASS,
                List.of("Pengukur kecepatan jaringan (Klik kanan / Goggles untuk lihat RPM)"));
        registerBlock(KineticBlockType.STRESSOMETER, NamedTextColor.RED, Material.CLOCK,
                List.of("Pengukur beban Stress jaringan (Klik kanan / Goggles untuk lihat SU)"));
        registerBlock(KineticBlockType.TURNTABLE, NamedTextColor.YELLOW, Material.OAK_SLAB,
                List.of("Memutar pemain/entitas yang berdiri di atasnya sesuai RPM"));

        // === 5. Processing & Automation Machines ===
        registerBlock(KineticBlockType.MILLSTONE, NamedTextColor.WHITE, Material.SMOOTH_STONE,
                List.of("Mesin Penggiling (4 SU/RPM)", "Klik kanan dengan Ore/Wheat/Cobblestone saat berputar"));
        registerBlock(KineticBlockType.CRUSHING_WHEEL, NamedTextColor.GRAY, Material.COBBLESTONE,
                List.of("Penghancur Tier Lanjut (8 SU/RPM)", "Klik kanan dengan Ore/Obsidian/Netherrack untuk hasil ekstra"));
        registerBlock(KineticBlockType.MECHANICAL_PRESS, NamedTextColor.AQUA, Material.IRON_BLOCK,
                List.of("Mesin Pres Hidrolik (8 SU/RPM)", "Pasang 1–2 blok di atas Depot untuk menekan Ingot -> Sheet"));
        registerBlock(KineticBlockType.MECHANICAL_MIXER, NamedTextColor.GOLD, Material.CAULDRON,
                List.of("Mesin Pengaduk (4 SU/RPM, min 32 RPM)", "Pasang 1–2 blok di atas Basin untuk mencampur Alloy/Dough"));
        registerBlock(KineticBlockType.BASIN, NamedTextColor.GRAY, Material.CAULDRON,
                List.of("Wadah pemrosesan untuk Mechanical Mixer", "Klik kanan untuk menaruh/mengambil item"));
        registerBlock(KineticBlockType.BLAZE_BURNER, NamedTextColor.RED, Material.MAGMA_BLOCK,
                List.of("Sumber panas untuk Basin & Steam Engine", "Klik kanan dengan Coal / Blaze Cake untuk menyalakan"));
        registerBlock(KineticBlockType.ENCASED_FAN, NamedTextColor.AQUA, Material.IRON_TRAPDOOR,
                List.of("Kipas Kinetik (2 SU/RPM)", "Mendorong item & Bulk Washing/Smoking/Blasting melalui Air/Api/Lava"));
        registerBlock(KineticBlockType.MECHANICAL_DRILL, NamedTextColor.GRAY, Material.IRON_BLOCK,
                List.of("Bor Otomatis (4 SU/RPM)", "Menghancurkan blok solid di depannya saat berputar"));
        registerBlock(KineticBlockType.MECHANICAL_SAW, NamedTextColor.YELLOW, Material.STONECUTTER,
                List.of("Gergaji Mekanik (4 SU/RPM)", "Klik kanan dengan Log -> 6x Planks, atau tebang kayu di depannya"));
        registerBlock(KineticBlockType.DEPLOYER, NamedTextColor.GOLD, Material.DISPENSER,
                List.of("Tangan Mekanik Otomatis (4 SU/RPM)", "Klik kanan untuk memberi item / operasi mekanik"));
        registerBlock(KineticBlockType.MECHANICAL_CRAFTER, NamedTextColor.GOLD, Material.CRAFTING_TABLE,
                List.of("Perakit Otomatis Tier Brass (2 SU/RPM)"));
        registerBlock(KineticBlockType.MECHANICAL_ARM, NamedTextColor.GOLD, Material.GOLD_BLOCK,
                List.of("Lengan Robotik Transfer Item (2 SU/RPM)"));

        // === 6. Logistics & Storage ===
        registerBlock(KineticBlockType.BELT, NamedTextColor.DARK_GRAY, Material.BLACK_CARPET,
                List.of("Sabuk Konveyor (1 SU/RPM)", "Menggerakkan item di atasnya saat terhubung tenaga kinetik"));
        registerBlock(KineticBlockType.DEPOT, NamedTextColor.GRAY, Material.POLISHED_ANDESITE_SLAB,
                List.of("Alas penampung item untuk diproses Mechanical Press", "Klik kanan untuk menaruh / mengambil item"));
        registerBlock(KineticBlockType.CHUTE, NamedTextColor.GRAY, Material.HOPPER,
                List.of("Saluran gravitasi — memindahkan item ke Depot/Basin/Chest di bawahnya"));
        registerBlock(KineticBlockType.SMART_CHUTE, NamedTextColor.GOLD, Material.HOPPER,
                List.of("Saluran pintar Brass Tier — transfer cepat dengan kontrol Redstone"));
        registerBlock(KineticBlockType.ANDESITE_FUNNEL, NamedTextColor.GRAY, Material.POLISHED_ANDESITE,
                List.of("Corong transfer 1 item per siklus antara container & Depot/Belt"));
        registerBlock(KineticBlockType.BRASS_FUNNEL, NamedTextColor.GOLD, Material.GOLD_BLOCK,
                List.of("Corong transfer cepat hingga 16 item per siklus"));
        registerBlock(KineticBlockType.ANDESITE_TUNNEL, NamedTextColor.GRAY, Material.POLISHED_ANDESITE,
                List.of("Terowongan pemisah jalur item pada Mechanical Belt"));
        registerBlock(KineticBlockType.BRASS_TUNNEL, NamedTextColor.GOLD, Material.GOLD_BLOCK,
                List.of("Terowongan pembagi & sinkronisasi item Tier Brass"));
        registerBlock(KineticBlockType.ITEM_VAULT, NamedTextColor.DARK_GRAY, Material.BARREL,
                List.of("Brankas penyimpanan industri berkapasitas besar"));
        registerBlock(KineticBlockType.WEIGHTED_EJECTOR, NamedTextColor.GOLD, Material.HEAVY_WEIGHTED_PRESSURE_PLATE,
                List.of("Pelontar item & pemain saat terhubung tenaga kinetik (2 SU/RPM)"));
        registerBlock(KineticBlockType.STOCK_LINK, NamedTextColor.GOLD, Material.COPPER_BULB,
                List.of("Penghubung jaringan logistik pabrik (Create 6.0 Logistics)"));
        registerBlock(KineticBlockType.PACKAGE_FROGPORT, NamedTextColor.GREEN, Material.COPPER_GRATE,
                List.of("Port pengiriman paket logistik otomatis (Create 6.0 Logistics)"));

        // === 7. Fluids & Piping ===
        registerBlock(KineticBlockType.FLUID_PIPE, NamedTextColor.GOLD, Material.COPPER_INGOT,
                List.of("Pipa tembaga penyalur fluida"));
        registerBlock(KineticBlockType.MECHANICAL_PUMP, NamedTextColor.GOLD, Material.COPPER_BLOCK,
                List.of("Pompa fluida kinetik (4 SU/RPM)"));
        registerBlock(KineticBlockType.FLUID_VALVE, NamedTextColor.GOLD, Material.COPPER_TRAPDOOR,
                List.of("Katup buka-tutup aliran fluida yang diputar secara kinetik"));
        registerBlock(KineticBlockType.FLUID_TANK, NamedTextColor.GOLD, Material.GLASS,
                List.of("Tangki fluida — panaskan dengan Blaze Burner untuk menyalakan Steam Engine"));
        registerBlock(KineticBlockType.SPOUT, NamedTextColor.GOLD, Material.COPPER_BLOCK,
                List.of("Pengisi fluida otomatis di atas Depot"));
        registerBlock(KineticBlockType.ITEM_DRAIN, NamedTextColor.GOLD, Material.COPPER_GRATE,
                List.of("Penguras fluida dari ember/botol"));
        registerBlock(KineticBlockType.HOSE_PULLEY, NamedTextColor.GOLD, Material.COPPER_BLOCK,
                List.of("Kerekan selang penguras & pengisi fluida area luas (4 SU/RPM)"));

        // === 8. Contraptions, Sails & Trains ===
        registerBlock(KineticBlockType.WHITE_SAIL, NamedTextColor.WHITE, Material.WHITE_WOOL,
                List.of("Layar kincir angin — pasang di sekitar Windmill Bearing untuk menaikkan SU"));
        registerBlock(KineticBlockType.MECHANICAL_BEARING, NamedTextColor.GRAY, Material.OAK_PLANKS,
                List.of("Poros putar struktur Contraption (4 SU/RPM)"));
        registerBlock(KineticBlockType.MECHANICAL_PISTON, NamedTextColor.GRAY, Material.PISTON,
                List.of("Piston dorong mekanik berbasis rotasi (4 SU/RPM)"));
        registerBlock(KineticBlockType.ROPE_PULLEY, NamedTextColor.GRAY, Material.OAK_PLANKS,
                List.of("Kerekan vertikal untuk platform & tambang (4 SU/RPM)"));
        registerBlock(KineticBlockType.ELEVATOR_PULLEY, NamedTextColor.GOLD, Material.GOLD_BLOCK,
                List.of("Kerekan lift bertingkat otomatis (4 SU/RPM)"));
        registerBlock(KineticBlockType.GANTRY_CARRIAGE, NamedTextColor.GRAY, Material.OAK_PLANKS,
                List.of("Kereta gerak linier di sepanjang poros Gantry (4 SU/RPM)"));
        registerBlock(KineticBlockType.LINEAR_CHASSIS, NamedTextColor.GRAY, Material.OAK_LOG,
                List.of("Rangka penghubung blok Contraption secara linier"));
        registerBlock(KineticBlockType.RADIAL_CHASSIS, NamedTextColor.GRAY, Material.DARK_OAK_LOG,
                List.of("Rangka penghubung blok Contraption secara radial"));
        registerBlock(KineticBlockType.CART_ASSEMBLER, NamedTextColor.GRAY, Material.RAIL,
                List.of("Perakit Contraption di atas Minecart"));
        registerBlock(KineticBlockType.TRAIN_TRACK, NamedTextColor.DARK_GRAY, Material.RAIL,
                List.of("Rel kereta industri skala besar"));
        registerBlock(KineticBlockType.TRAIN_STATION, NamedTextColor.DARK_GRAY, Material.IRON_BLOCK,
                List.of("Stasiun perakitan & pemberhentian kereta"));
        registerBlock(KineticBlockType.TRAIN_CONTROLS, NamedTextColor.GOLD, Material.LEVER,
                List.of("Panel kendali masinis kereta & Contraption"));

        // === 9. Structural Casings & Building Blocks ===
        registerBlock(KineticBlockType.ANDESITE_CASING, NamedTextColor.GRAY, Material.STRIPPED_OAK_LOG,
                List.of("Casing struktural Tier 1 (Andesite)"));
        registerBlock(KineticBlockType.COPPER_CASING, NamedTextColor.GOLD, Material.WAXED_COPPER_BLOCK,
                List.of("Casing tahan air Tier 2 (Copper)"));
        registerBlock(KineticBlockType.BRASS_CASING, NamedTextColor.GOLD, Material.STRIPPED_DARK_OAK_LOG,
                List.of("Casing presisi tinggi Tier 3 (Brass)"));
        registerBlock(KineticBlockType.RAILWAY_CASING, NamedTextColor.DARK_GRAY, Material.OBSIDIAN,
                List.of("Casing baja-obsidian untuk kereta & infrastruktur berat"));
        registerBlock(KineticBlockType.INDUSTRIAL_IRON_BLOCK, NamedTextColor.DARK_GRAY, Material.DEEPSLATE_TILES,
                List.of("Blok besi industri dekoratif untuk pabrik"));
    }

    private void registerItem(String id, String displayName, NamedTextColor color, Material baseMaterial, List<String> lore) {
        register(new ItemDefinition(id, displayName, color, baseMaterial, lore, null, null));
    }

    private void registerBlock(KineticBlockType type, NamedTextColor color, Material baseMaterial, List<String> lore) {
        register(new ItemDefinition(type.id(), type.displayName(), color, baseMaterial, lore, type, null));
    }

    private void register(ItemDefinition def) {
        definitions.put(def.id(), def);
    }

    public Set<String> allIds() {
        return definitions.keySet();
    }

    public int totalRegisteredCount() {
        return definitions.size();
    }

    public String normalizeId(String id) {
        if (id == null) return null;
        String lower = id.toLowerCase();
        return LEGACY_ALIASES.getOrDefault(lower, lower);
    }

    public ItemDefinition getDefinition(String id) {
        if (id == null) return null;
        return definitions.get(normalizeId(id));
    }

    public ItemStack createItem(String id, int amount) {
        ItemDefinition def = getDefinition(id);
        if (def == null) return null;

        ItemStack stack = new ItemStack(def.baseMaterial(), Math.max(1, amount));
        ItemMeta meta = stack.getItemMeta();
        meta.displayName(Component.text(def.displayName(), def.color()).decoration(TextDecoration.ITALIC, false));
        meta.lore(def.lore().stream()
                .map(line -> Component.text(line, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false))
                .toList());
        meta.getPersistentDataContainer().set(itemIdKey, PersistentDataType.STRING, def.id());
        meta.setItemModel(new NamespacedKey(NAMESPACE, def.id()));

        if (def.equipSlot() != null) {
            EquippableComponent equippable = meta.getEquippable();
            equippable.setSlot(def.equipSlot());
            equippable.setSwappable(true);
            equippable.setCameraOverlay(null);
            meta.setEquippable(equippable);
        }

        if (ID_EXTENDO_GRIP.equals(def.id())) {
            meta.addAttributeModifier(
                    Attribute.BLOCK_INTERACTION_RANGE,
                    new AttributeModifier(extendoReachKey, 3.0, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.HAND)
            );
        }

        stack.setItemMeta(meta);
        return stack;
    }

    public ItemStack createBlockItem(KineticBlockType type, int amount) {
        return createItem(type.id(), amount);
    }

    public String getCustomItemId(ItemStack stack) {
        if (stack == null || stack.getType().isAir() || !stack.hasItemMeta()) {
            return null;
        }
        String raw = stack.getItemMeta().getPersistentDataContainer().get(itemIdKey, PersistentDataType.STRING);
        return normalizeId(raw);
    }

    /**
     * Resolves an ItemStack to a canonical namespaced ID ("cogworks:<id>" or "minecraft:<key>").
     */
    public String toCanonicalId(ItemStack stack) {
        if (stack == null || stack.getType().isAir()) return null;
        String custom = getCustomItemId(stack);
        if (custom != null) {
            return NAMESPACE + ":" + custom;
        }
        return stack.getType().getKey().toString();
    }

    /**
     * Reconstructs an ItemStack from a canonical namespaced ID ("cogworks:<id>" or "minecraft:<key>").
     */
    public ItemStack fromCanonicalId(String canonicalId, int amount) {
        if (canonicalId == null || amount <= 0) return null;
        if (canonicalId.startsWith(NAMESPACE + ":")) {
            return createItem(canonicalId.substring((NAMESPACE + ":").length()), amount);
        }
        String matKey = canonicalId.startsWith("minecraft:") ? canonicalId.substring("minecraft:".length()) : canonicalId;
        Material mat = Material.matchMaterial(matKey);
        return mat != null ? new ItemStack(mat, amount) : null;
    }

    public KineticBlockType getKineticBlockType(ItemStack stack) {
        String id = getCustomItemId(stack);
        if (id == null) return null;
        ItemDefinition def = definitions.get(id);
        return def != null ? def.blockType() : null;
    }

    public boolean isWrench(ItemStack stack) {
        return ID_WRENCH.equals(getCustomItemId(stack));
    }

    public boolean isGoggles(ItemStack stack) {
        return ID_ENGINEERS_GOGGLES.equals(getCustomItemId(stack));
    }

    public boolean isSandPaper(ItemStack stack) {
        String id = getCustomItemId(stack);
        return ID_SAND_PAPER.equals(id) || ID_RED_SAND_PAPER.equals(id);
    }

    public boolean isBacktank(ItemStack stack) {
        return ID_COPPER_BACKTANK.equals(getCustomItemId(stack));
    }

    public void registerCraftingAndSmeltingRecipes() {
        // === Furnace Smelting (Crushed Raw Ores, Raw Zinc, Wheat Flour & Dough) ===
        addCustomFurnace("smelt_crushed_iron", new ItemStack(Material.IRON_INGOT, 1), ID_CRUSHED_RAW_IRON, 0.7f, 200);
        addCustomFurnace("smelt_crushed_copper", new ItemStack(Material.COPPER_INGOT, 1), ID_CRUSHED_RAW_COPPER, 0.7f, 200);
        addCustomFurnace("smelt_crushed_gold", new ItemStack(Material.GOLD_INGOT, 1), ID_CRUSHED_RAW_GOLD, 1.0f, 200);
        addCustomFurnace("smelt_crushed_zinc", createItem(ID_ZINC_INGOT, 1), ID_CRUSHED_RAW_ZINC, 0.7f, 200);
        addCustomFurnace("smelt_raw_zinc", createItem(ID_ZINC_INGOT, 1), ID_RAW_ZINC, 0.7f, 200);
        addCustomFurnace("smelt_wheat_flour", new ItemStack(Material.BREAD, 1), ID_WHEAT_FLOUR, 0.35f, 150);
        addCustomFurnace("smelt_dough", new ItemStack(Material.BREAD, 1), ID_DOUGH, 0.35f, 120);

        // === Alloys, Ingots, Nuggets & Materials ===
        ShapedRecipe alloy = new ShapedRecipe(new NamespacedKey(plugin, "recipe_andesite_alloy"), createItem(ID_ANDESITE_ALLOY, 2));
        alloy.shape("AN", "NA");
        alloy.setIngredient('A', Material.ANDESITE);
        alloy.setIngredient('N', Material.IRON_NUGGET);
        addShapedSafe(alloy);

        ShapedRecipe rawZinc = new ShapedRecipe(new NamespacedKey(plugin, "recipe_raw_zinc"), createItem(ID_RAW_ZINC, 2));
        rawZinc.shape("DS", "SD");
        rawZinc.setIngredient('D', Material.COBBLED_DEEPSLATE);
        rawZinc.setIngredient('S', Material.IRON_NUGGET);
        addShapedSafe(rawZinc);

        ShapelessRecipe brassIngot = new ShapelessRecipe(new NamespacedKey(plugin, "recipe_brass_ingot"), createItem(ID_BRASS_INGOT, 2));
        brassIngot.addIngredient(Material.COPPER_INGOT);
        brassIngot.addIngredient(new RecipeChoice.ExactChoice(createItem(ID_ZINC_INGOT, 1)));
        addShapelessSafe(brassIngot);

        ShapelessRecipe zincNuggets = new ShapelessRecipe(new NamespacedKey(plugin, "recipe_zinc_nuggets"), createItem(ID_ZINC_NUGGET, 9));
        zincNuggets.addIngredient(new RecipeChoice.ExactChoice(createItem(ID_ZINC_INGOT, 1)));
        addShapelessSafe(zincNuggets);

        ShapelessRecipe brassNuggets = new ShapelessRecipe(new NamespacedKey(plugin, "recipe_brass_nuggets"), createItem(ID_BRASS_NUGGET, 9));
        brassNuggets.addIngredient(new RecipeChoice.ExactChoice(createItem(ID_BRASS_INGOT, 1)));
        addShapelessSafe(brassNuggets);

        ShapelessRecipe copperNuggets = new ShapelessRecipe(new NamespacedKey(plugin, "recipe_copper_nuggets"), createItem(ID_COPPER_NUGGET, 9));
        copperNuggets.addIngredient(Material.COPPER_INGOT);
        addShapelessSafe(copperNuggets);

        ShapedRecipe roseQuartz = new ShapedRecipe(new NamespacedKey(plugin, "recipe_rose_quartz"), createItem(ID_ROSE_QUARTZ, 1));
        roseQuartz.shape("RRR", "RQR", "RRR");
        roseQuartz.setIngredient('R', Material.REDSTONE);
        roseQuartz.setIngredient('Q', Material.QUARTZ);
        addShapedSafe(roseQuartz);

        ShapelessRecipe sandPaper = new ShapelessRecipe(new NamespacedKey(plugin, "recipe_sand_paper"), createItem(ID_SAND_PAPER, 1));
        sandPaper.addIngredient(Material.PAPER);
        sandPaper.addIngredient(Material.SAND);
        addShapelessSafe(sandPaper);

        ShapelessRecipe redSandPaper = new ShapelessRecipe(new NamespacedKey(plugin, "recipe_red_sand_paper"), createItem(ID_RED_SAND_PAPER, 1));
        redSandPaper.addIngredient(Material.PAPER);
        redSandPaper.addIngredient(Material.RED_SAND);
        addShapelessSafe(redSandPaper);

        ShapelessRecipe polishedQuartz = new ShapelessRecipe(new NamespacedKey(plugin, "recipe_polished_rose_quartz"), createItem(ID_POLISHED_ROSE_QUARTZ, 1));
        polishedQuartz.addIngredient(new RecipeChoice.ExactChoice(createItem(ID_ROSE_QUARTZ, 1)));
        polishedQuartz.addIngredient(new RecipeChoice.ExactChoice(createItem(ID_SAND_PAPER, 1)));
        addShapelessSafe(polishedQuartz);

        ShapedRecipe electronTube = new ShapedRecipe(new NamespacedKey(plugin, "recipe_electron_tube"), createItem(ID_ELECTRON_TUBE, 1));
        electronTube.shape("P", "S");
        electronTube.setIngredient('P', new RecipeChoice.ExactChoice(createItem(ID_POLISHED_ROSE_QUARTZ, 1)));
        electronTube.setIngredient('S', new RecipeChoice.ExactChoice(createItem(ID_IRON_SHEET, 1)));
        addShapedSafe(electronTube);

        ShapedRecipe precisionMech = new ShapedRecipe(new NamespacedKey(plugin, "recipe_precision_mechanism"), createItem(ID_PRECISION_MECHANISM, 1));
        precisionMech.shape(" N ", "CGL", " N ");
        precisionMech.setIngredient('N', Material.IRON_NUGGET);
        precisionMech.setIngredient('C', new RecipeChoice.ExactChoice(createBlockItem(KineticBlockType.COGWHEEL, 1)));
        precisionMech.setIngredient('G', new RecipeChoice.ExactChoice(createItem(ID_GOLDEN_SHEET, 1)));
        precisionMech.setIngredient('L', new RecipeChoice.ExactChoice(createBlockItem(KineticBlockType.LARGE_COGWHEEL, 1)));
        addShapedSafe(precisionMech);

        ShapedRecipe propeller = new ShapedRecipe(new NamespacedKey(plugin, "recipe_propeller"), createItem(ID_PROPELLER, 1));
        propeller.shape(" S ", "SAS", " S ");
        propeller.setIngredient('S', new RecipeChoice.ExactChoice(createItem(ID_IRON_SHEET, 1)));
        propeller.setIngredient('A', new RecipeChoice.ExactChoice(createItem(ID_ANDESITE_ALLOY, 1)));
        addShapedSafe(propeller);

        ShapedRecipe whisk = new ShapedRecipe(new NamespacedKey(plugin, "recipe_whisk"), createItem(ID_WHISK, 1));
        whisk.shape(" A ", "SIS", "SSS");
        whisk.setIngredient('A', new RecipeChoice.ExactChoice(createItem(ID_ANDESITE_ALLOY, 1)));
        whisk.setIngredient('S', new RecipeChoice.ExactChoice(createItem(ID_IRON_SHEET, 1)));
        whisk.setIngredient('I', Material.IRON_INGOT);
        addShapedSafe(whisk);

        ShapedRecipe brassHand = new ShapedRecipe(new NamespacedKey(plugin, "recipe_brass_hand"), createItem(ID_BRASS_HAND, 1));
        brassHand.shape(" A ", "BBB", " B ");
        brassHand.setIngredient('A', new RecipeChoice.ExactChoice(createItem(ID_ANDESITE_ALLOY, 1)));
        brassHand.setIngredient('B', new RecipeChoice.ExactChoice(createItem(ID_BRASS_SHEET, 1)));
        addShapedSafe(brassHand);

        ShapelessRecipe blazeCake = new ShapelessRecipe(new NamespacedKey(plugin, "recipe_blaze_cake"), createItem(ID_BLAZE_CAKE, 1));
        blazeCake.addIngredient(new RecipeChoice.ExactChoice(createItem(ID_CINDER_FLOUR, 1)));
        blazeCake.addIngredient(Material.SUGAR);
        blazeCake.addIngredient(Material.EGG);
        addShapelessSafe(blazeCake);

        ShapelessRecipe dough = new ShapelessRecipe(new NamespacedKey(plugin, "recipe_dough"), createItem(ID_DOUGH, 1));
        dough.addIngredient(new RecipeChoice.ExactChoice(createItem(ID_WHEAT_FLOUR, 1)));
        dough.addIngredient(Material.WATER_BUCKET);
        addShapelessSafe(dough);

        ShapelessRecipe buildersTea = new ShapelessRecipe(new NamespacedKey(plugin, "recipe_builders_tea"), createItem(ID_BUILDERS_TEA, 1));
        buildersTea.addIngredient(Material.MILK_BUCKET);
        buildersTea.addIngredient(Material.OAK_LEAVES);
        buildersTea.addIngredient(Material.GLASS_BOTTLE);
        addShapelessSafe(buildersTea);

        // === Tools & Equipment ===
        ShapedRecipe wrench = new ShapedRecipe(new NamespacedKey(plugin, "recipe_wrench"), createItem(ID_WRENCH, 1));
        wrench.shape("GG", "GA", " S");
        wrench.setIngredient('G', Material.GOLD_INGOT);
        wrench.setIngredient('A', Material.ANDESITE);
        wrench.setIngredient('S', Material.STICK);
        addShapedSafe(wrench);

        ShapedRecipe goggles = new ShapedRecipe(new NamespacedKey(plugin, "recipe_goggles"), createItem(ID_ENGINEERS_GOGGLES, 1));
        goggles.shape(" S ", "GPG");
        goggles.setIngredient('S', Material.STRING);
        goggles.setIngredient('G', Material.GLASS);
        goggles.setIngredient('P', Material.GOLD_INGOT);
        addShapedSafe(goggles);

        ShapedRecipe superGlue = new ShapedRecipe(new NamespacedKey(plugin, "recipe_super_glue"), createItem(ID_SUPER_GLUE, 1));
        superGlue.shape("SI", "NS");
        superGlue.setIngredient('S', Material.SLIME_BALL);
        superGlue.setIngredient('I', new RecipeChoice.ExactChoice(createItem(ID_IRON_SHEET, 1)));
        superGlue.setIngredient('N', Material.IRON_NUGGET);
        addShapedSafe(superGlue);

        ShapedRecipe extendo = new ShapedRecipe(new NamespacedKey(plugin, "recipe_extendo_grip"), createItem(ID_EXTENDO_GRIP, 1));
        extendo.shape(" B ", "SMS", " S ");
        extendo.setIngredient('B', new RecipeChoice.ExactChoice(createItem(ID_BRASS_HAND, 1)));
        extendo.setIngredient('S', Material.STICK);
        extendo.setIngredient('M', new RecipeChoice.ExactChoice(createItem(ID_PRECISION_MECHANISM, 1)));
        addShapedSafe(extendo);

        ShapedRecipe potatoCannon = new ShapedRecipe(new NamespacedKey(plugin, "recipe_potato_cannon"), createItem(ID_POTATO_CANNON, 1));
        potatoCannon.shape("CP ", "PM ", "  A");
        potatoCannon.setIngredient('C', Material.COPPER_INGOT);
        potatoCannon.setIngredient('P', new RecipeChoice.ExactChoice(createBlockItem(KineticBlockType.FLUID_PIPE, 1)));
        potatoCannon.setIngredient('M', new RecipeChoice.ExactChoice(createItem(ID_PRECISION_MECHANISM, 1)));
        potatoCannon.setIngredient('A', new RecipeChoice.ExactChoice(createItem(ID_ANDESITE_ALLOY, 1)));
        addShapedSafe(potatoCannon);

        ShapedRecipe backtank = new ShapedRecipe(new NamespacedKey(plugin, "recipe_copper_backtank"), createItem(ID_COPPER_BACKTANK, 1));
        backtank.shape("ASA", "CBC", " C ");
        backtank.setIngredient('A', new RecipeChoice.ExactChoice(createItem(ID_ANDESITE_ALLOY, 1)));
        backtank.setIngredient('S', new RecipeChoice.ExactChoice(createBlockItem(KineticBlockType.SHAFT, 1)));
        backtank.setIngredient('C', Material.COPPER_INGOT);
        backtank.setIngredient('B', Material.COPPER_BLOCK);
        addShapedSafe(backtank);

        // === Core Kinetic Blocks & Machines ===
        ShapedRecipe shaft = new ShapedRecipe(new NamespacedKey(plugin, "recipe_shaft"), createBlockItem(KineticBlockType.SHAFT, 8));
        shaft.shape("A", "A");
        shaft.setIngredient('A', Material.ANDESITE);
        addShapedSafe(shaft);

        ShapedRecipe cog = new ShapedRecipe(new NamespacedKey(plugin, "recipe_cogwheel"), createBlockItem(KineticBlockType.COGWHEEL, 4));
        cog.shape(" P ", "PAP", " P ");
        cog.setIngredient('P', Material.OAK_PLANKS);
        cog.setIngredient('A', Material.ANDESITE);
        addShapedSafe(cog);

        ShapedRecipe largeCog = new ShapedRecipe(new NamespacedKey(plugin, "recipe_large_cogwheel"), createBlockItem(KineticBlockType.LARGE_COGWHEEL, 2));
        largeCog.shape("PPP", "PAP", "PPP");
        largeCog.setIngredient('P', Material.OAK_PLANKS);
        largeCog.setIngredient('A', Material.ANDESITE);
        addShapedSafe(largeCog);

        ShapedRecipe waterWheel = new ShapedRecipe(new NamespacedKey(plugin, "recipe_water_wheel"), createBlockItem(KineticBlockType.WATER_WHEEL, 1));
        waterWheel.shape("SSS", "SAS", "SSS");
        waterWheel.setIngredient('S', Material.OAK_SLAB);
        waterWheel.setIngredient('A', Material.ANDESITE);
        addShapedSafe(waterWheel);

        ShapedRecipe crank = new ShapedRecipe(new NamespacedKey(plugin, "recipe_hand_crank"), createBlockItem(KineticBlockType.HAND_CRANK, 1));
        crank.shape("PPP", "  A");
        crank.setIngredient('P', Material.OAK_PLANKS);
        crank.setIngredient('A', Material.ANDESITE);
        addShapedSafe(crank);

        ShapedRecipe gearbox = new ShapedRecipe(new NamespacedKey(plugin, "recipe_gearbox"), createBlockItem(KineticBlockType.GEARBOX, 1));
        gearbox.shape(" P ", "PAP", " P ");
        gearbox.setIngredient('P', Material.STRIPPED_OAK_LOG);
        gearbox.setIngredient('A', Material.IRON_INGOT);
        addShapedSafe(gearbox);

        ShapedRecipe millstone = new ShapedRecipe(new NamespacedKey(plugin, "recipe_millstone"), createBlockItem(KineticBlockType.MILLSTONE, 1));
        millstone.shape(" P ", " C ", " S ");
        millstone.setIngredient('P', Material.OAK_PLANKS);
        millstone.setIngredient('C', Material.ANDESITE);
        millstone.setIngredient('S', Material.SMOOTH_STONE);
        addShapedSafe(millstone);

        ShapedRecipe press = new ShapedRecipe(new NamespacedKey(plugin, "recipe_mechanical_press"), createBlockItem(KineticBlockType.MECHANICAL_PRESS, 1));
        press.shape(" A ", " P ", " I ");
        press.setIngredient('A', Material.ANDESITE);
        press.setIngredient('P', Material.OAK_PLANKS);
        press.setIngredient('I', Material.IRON_BLOCK);
        addShapedSafe(press);

        ShapedRecipe mixer = new ShapedRecipe(new NamespacedKey(plugin, "recipe_mechanical_mixer"), createBlockItem(KineticBlockType.MECHANICAL_MIXER, 1));
        mixer.shape(" C ", " P ", " W ");
        mixer.setIngredient('C', new RecipeChoice.ExactChoice(createBlockItem(KineticBlockType.COGWHEEL, 1)));
        mixer.setIngredient('P', Material.OAK_PLANKS);
        mixer.setIngredient('W', new RecipeChoice.ExactChoice(createItem(ID_WHISK, 1)));
        addShapedSafe(mixer);

        ShapedRecipe basin = new ShapedRecipe(new NamespacedKey(plugin, "recipe_basin"), createBlockItem(KineticBlockType.BASIN, 1));
        basin.shape("A A", "AAA");
        basin.setIngredient('A', new RecipeChoice.ExactChoice(createItem(ID_ANDESITE_ALLOY, 1)));
        addShapedSafe(basin);

        ShapedRecipe depot = new ShapedRecipe(new NamespacedKey(plugin, "recipe_depot"), createBlockItem(KineticBlockType.DEPOT, 1));
        depot.shape(" A ", " P ");
        depot.setIngredient('A', Material.ANDESITE);
        depot.setIngredient('P', Material.OAK_PLANKS);
        addShapedSafe(depot);

        ShapedRecipe belt = new ShapedRecipe(new NamespacedKey(plugin, "recipe_belt"), createBlockItem(KineticBlockType.BELT, 2));
        belt.shape("KKK", "KKK");
        belt.setIngredient('K', Material.DRIED_KELP);
        addShapedSafe(belt);

        ShapedRecipe fan = new ShapedRecipe(new NamespacedKey(plugin, "recipe_encased_fan"), createBlockItem(KineticBlockType.ENCASED_FAN, 1));
        fan.shape(" S ", " C ", " P ");
        fan.setIngredient('S', new RecipeChoice.ExactChoice(createBlockItem(KineticBlockType.SHAFT, 1)));
        fan.setIngredient('C', Material.STRIPPED_OAK_LOG);
        fan.setIngredient('P', new RecipeChoice.ExactChoice(createItem(ID_PROPELLER, 1)));
        addShapedSafe(fan);

        ShapedRecipe drill = new ShapedRecipe(new NamespacedKey(plugin, "recipe_mechanical_drill"), createBlockItem(KineticBlockType.MECHANICAL_DRILL, 1));
        drill.shape(" A ", "AIA", " C ");
        drill.setIngredient('A', new RecipeChoice.ExactChoice(createItem(ID_ANDESITE_ALLOY, 1)));
        drill.setIngredient('I', Material.IRON_INGOT);
        drill.setIngredient('C', Material.STRIPPED_OAK_LOG);
        addShapedSafe(drill);

        ShapedRecipe saw = new ShapedRecipe(new NamespacedKey(plugin, "recipe_mechanical_saw"), createBlockItem(KineticBlockType.MECHANICAL_SAW, 1));
        saw.shape(" S ", "SIS", " C ");
        saw.setIngredient('S', new RecipeChoice.ExactChoice(createItem(ID_IRON_SHEET, 1)));
        saw.setIngredient('I', Material.IRON_INGOT);
        saw.setIngredient('C', Material.STRIPPED_OAK_LOG);
        addShapedSafe(saw);

        ShapedRecipe chute = new ShapedRecipe(new NamespacedKey(plugin, "recipe_chute"), createBlockItem(KineticBlockType.CHUTE, 4));
        chute.shape("S", "I", "S");
        chute.setIngredient('S', new RecipeChoice.ExactChoice(createItem(ID_IRON_SHEET, 1)));
        chute.setIngredient('I', Material.IRON_INGOT);
        addShapedSafe(chute);

        ShapedRecipe fluidPipe = new ShapedRecipe(new NamespacedKey(plugin, "recipe_fluid_pipe"), createBlockItem(KineticBlockType.FLUID_PIPE, 4));
        fluidPipe.shape("SCS");
        fluidPipe.setIngredient('S', new RecipeChoice.ExactChoice(createItem(ID_COPPER_SHEET, 1)));
        fluidPipe.setIngredient('C', Material.COPPER_INGOT);
        addShapedSafe(fluidPipe);

        ShapedRecipe fluidTank = new ShapedRecipe(new NamespacedKey(plugin, "recipe_fluid_tank"), createBlockItem(KineticBlockType.FLUID_TANK, 1));
        fluidTank.shape("S", "G", "S");
        fluidTank.setIngredient('S', new RecipeChoice.ExactChoice(createItem(ID_COPPER_SHEET, 1)));
        fluidTank.setIngredient('G', Material.GLASS);
        addShapedSafe(fluidTank);

        ShapedRecipe steamEngine = new ShapedRecipe(new NamespacedKey(plugin, "recipe_steam_engine"), createBlockItem(KineticBlockType.STEAM_ENGINE, 1));
        steamEngine.shape("G", "A", "C");
        steamEngine.setIngredient('G', new RecipeChoice.ExactChoice(createItem(ID_GOLDEN_SHEET, 1)));
        steamEngine.setIngredient('A', new RecipeChoice.ExactChoice(createItem(ID_ANDESITE_ALLOY, 1)));
        steamEngine.setIngredient('C', Material.COPPER_BLOCK);
        addShapedSafe(steamEngine);

        ShapedRecipe blazeBurner = new ShapedRecipe(new NamespacedKey(plugin, "recipe_blaze_burner"), createBlockItem(KineticBlockType.BLAZE_BURNER, 1));
        blazeBurner.shape(" B ", "BSB", " N ");
        blazeBurner.setIngredient('B', Material.IRON_BARS);
        blazeBurner.setIngredient('S', new RecipeChoice.ExactChoice(createItem(ID_IRON_SHEET, 1)));
        blazeBurner.setIngredient('N', Material.NETHERRACK);
        addShapedSafe(blazeBurner);

        ShapedRecipe speedController = new ShapedRecipe(new NamespacedKey(plugin, "recipe_rotation_speed_controller"),
                createBlockItem(KineticBlockType.ROTATION_SPEED_CONTROLLER, 1));
        speedController.shape("M", "B");
        speedController.setIngredient('M', new RecipeChoice.ExactChoice(createItem(ID_PRECISION_MECHANISM, 1)));
        speedController.setIngredient('B', new RecipeChoice.ExactChoice(createItem(ID_BRASS_INGOT, 1)));
        addShapedSafe(speedController);

        ShapedRecipe sail = new ShapedRecipe(new NamespacedKey(plugin, "recipe_white_sail"), createBlockItem(KineticBlockType.WHITE_SAIL, 2));
        sail.shape("WS", "SA");
        sail.setIngredient('W', Material.WHITE_WOOL);
        sail.setIngredient('S', Material.STICK);
        sail.setIngredient('A', new RecipeChoice.ExactChoice(createItem(ID_ANDESITE_ALLOY, 1)));
        addShapedSafe(sail);

        ShapedRecipe windmill = new ShapedRecipe(new NamespacedKey(plugin, "recipe_windmill_bearing"), createBlockItem(KineticBlockType.WINDMILL_BEARING, 1));
        windmill.shape("P", "S", "H");
        windmill.setIngredient('P', Material.OAK_SLAB);
        windmill.setIngredient('S', Material.SMOOTH_STONE);
        windmill.setIngredient('H', new RecipeChoice.ExactChoice(createBlockItem(KineticBlockType.SHAFT, 1)));
        addShapedSafe(windmill);
    }

    private void addCustomFurnace(String key, ItemStack result, String inputItemId, float exp, int cookTime) {
        addFurnaceSafe(new FurnaceRecipe(
                new NamespacedKey(plugin, key),
                result,
                new RecipeChoice.ExactChoice(createItem(inputItemId, 1)),
                exp,
                cookTime
        ));
    }

    private void addShapedSafe(ShapedRecipe recipe) {
        Bukkit.removeRecipe(recipe.getKey());
        Bukkit.addRecipe(recipe);
    }

    private void addShapelessSafe(ShapelessRecipe recipe) {
        Bukkit.removeRecipe(recipe.getKey());
        Bukkit.addRecipe(recipe);
    }

    private void addFurnaceSafe(FurnaceRecipe recipe) {
        Bukkit.removeRecipe(recipe.getKey());
        Bukkit.addRecipe(recipe);
    }
}
