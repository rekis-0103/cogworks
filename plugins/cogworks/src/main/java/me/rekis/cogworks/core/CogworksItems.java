package me.rekis.cogworks.core;

import me.rekis.cogworks.kinetic.KineticBlockType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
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
 */
public final class CogworksItems {

    public static final String NAMESPACE = "cogworks";

    public static final String ID_ANDESITE_ALLOY = "andesite_alloy";
    public static final String ID_PROCESSED_IRON = "processed_iron";
    public static final String ID_PROCESSED_COPPER = "processed_copper";
    public static final String ID_IRON_SHEET = "iron_sheet";
    public static final String ID_COPPER_SHEET = "copper_sheet";
    public static final String ID_GOLD_SHEET = "gold_sheet";
    public static final String ID_WRENCH = "wrench";
    public static final String ID_ENGINEERS_GOGGLES = "engineers_goggles";

    private final Plugin plugin;
    private final NamespacedKey itemIdKey;
    private final Map<String, ItemDefinition> definitions = new LinkedHashMap<>();

    public record ItemDefinition(
            String id,
            String displayName,
            NamedTextColor color,
            Material baseMaterial,
            List<String> lore,
            KineticBlockType blockType,
            boolean helmetEquippable
    ) {}

    public CogworksItems(Plugin plugin) {
        this.plugin = plugin;
        this.itemIdKey = new NamespacedKey(plugin, "item_id");
        registerDefaults();
    }

    private void registerDefaults() {
        // Processed & Industrial Materials
        register(new ItemDefinition(
                ID_ANDESITE_ALLOY, "Andesite Alloy", NamedTextColor.GRAY, Material.IRON_INGOT,
                List.of("Paduan dasar untuk seluruh komponen kinetik Tier 1."), null, false
        ));
        register(new ItemDefinition(
                ID_PROCESSED_IRON, "Processed Iron", NamedTextColor.WHITE, Material.RAW_IRON,
                List.of("Hasil gilingan Millstone — lebur di Furnace menjadi Iron Ingot."), null, false
        ));
        register(new ItemDefinition(
                ID_PROCESSED_COPPER, "Processed Copper", NamedTextColor.GOLD, Material.RAW_COPPER,
                List.of("Hasil gilingan Millstone — lebur di Furnace menjadi Copper Ingot."), null, false
        ));
        register(new ItemDefinition(
                ID_IRON_SHEET, "Iron Sheet", NamedTextColor.WHITE, Material.PAPER,
                List.of("Pelat besi hasil Mechanical Press untuk mesin & kontrak industri."), null, false
        ));
        register(new ItemDefinition(
                ID_COPPER_SHEET, "Copper Sheet", NamedTextColor.GOLD, Material.PAPER,
                List.of("Pelat tembaga hasil Mechanical Press untuk pipa & komponen listrik."), null, false
        ));
        register(new ItemDefinition(
                ID_GOLD_SHEET, "Gold Sheet", NamedTextColor.YELLOW, Material.PAPER,
                List.of("Pelat emas hasil Mechanical Press untuk mekanisme presisi."), null, false
        ));

        // Tools
        register(new ItemDefinition(
                ID_WRENCH, "Wrench", NamedTextColor.GOLD, Material.BLAZE_ROD,
                List.of("Klik kanan: Putar sumbu / atur RPM", "Shift + Klik kanan: Bongkar cepat blok Cogworks"), null, false
        ));
        register(new ItemDefinition(
                ID_ENGINEERS_GOGGLES, "Engineer's Goggles", NamedTextColor.GOLD, Material.PAPER,
                List.of("Pakai di slot helm untuk melihat RPM, SU, dan diagnosis konflik."), null, true
        ));

        // Generators
        registerBlock(KineticBlockType.HAND_CRANK, NamedTextColor.YELLOW, Material.OAK_FENCE,
                List.of("Generator Manual: 32 RPM | 256 SU", "Klik kanan untuk memutar, Shift+Klik untuk balik arah"));
        registerBlock(KineticBlockType.WATER_WHEEL, NamedTextColor.AQUA, Material.OAK_LOG,
                List.of("Generator Air: 8 RPM | 256 SU", "Alirkan air di samping kincir untuk berputar"));
        registerBlock(KineticBlockType.LARGE_WATER_WHEEL, NamedTextColor.AQUA, Material.DARK_OAK_LOG,
                List.of("Generator Air Besar: 4 RPM | 512 SU", "Torsi tinggi untuk mesin berbeban berat"));
        registerBlock(KineticBlockType.CREATIVE_MOTOR, NamedTextColor.LIGHT_PURPLE, Material.PURPLE_CONCRETE,
                List.of("Generator Creative: 32 RPM (atur RPM dengan Wrench)", "Kapasitas Stress sangat besar"));

        // Transmission & Control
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

        // Phase 1 MVP Processing Machines
        registerBlock(KineticBlockType.MILLSTONE, NamedTextColor.WHITE, Material.SMOOTH_STONE,
                List.of("Mesin Penggiling (Beban 4 SU/RPM)", "Klik kanan dengan Ore/Wheat/Cobblestone saat berputar"));
        registerBlock(KineticBlockType.MECHANICAL_PRESS, NamedTextColor.AQUA, Material.IRON_BLOCK,
                List.of("Mesin Pres Hidrolik (Beban 8 SU/RPM)", "Pasang 1–2 blok di atas Depot untuk menekan Ingot -> Sheet"));
        registerBlock(KineticBlockType.DEPOT, NamedTextColor.GRAY, Material.POLISHED_ANDESITE_SLAB,
                List.of("Alas penampung item untuk diproses Mechanical Press", "Klik kanan untuk menaruh / mengambil item"));
    }

    private void registerBlock(KineticBlockType type, NamedTextColor color, Material baseMaterial, List<String> lore) {
        register(new ItemDefinition(type.id(), type.displayName(), color, baseMaterial, lore, type, false));
    }

    private void register(ItemDefinition def) {
        definitions.put(def.id(), def);
    }

    public Set<String> allIds() {
        return definitions.keySet();
    }

    public ItemDefinition getDefinition(String id) {
        return id == null ? null : definitions.get(id.toLowerCase());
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

        if (def.helmetEquippable()) {
            EquippableComponent equippable = meta.getEquippable();
            equippable.setSlot(EquipmentSlot.HEAD);
            equippable.setSwappable(true);
            equippable.setCameraOverlay(null);
            meta.setEquippable(equippable);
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
        return stack.getItemMeta().getPersistentDataContainer().get(itemIdKey, PersistentDataType.STRING);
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

    public void registerCraftingAndSmeltingRecipes() {
        // Smelting Processed Iron / Copper -> Vanilla Ingots (Early Game Chain!)
        addFurnaceSafe(new FurnaceRecipe(
                new NamespacedKey(plugin, "smelt_processed_iron"),
                new ItemStack(Material.IRON_INGOT, 1),
                new RecipeChoice.ExactChoice(createItem(ID_PROCESSED_IRON, 1)),
                0.7f,
                200
        ));
        addFurnaceSafe(new FurnaceRecipe(
                new NamespacedKey(plugin, "smelt_processed_copper"),
                new ItemStack(Material.COPPER_INGOT, 1),
                new RecipeChoice.ExactChoice(createItem(ID_PROCESSED_COPPER, 1)),
                0.7f,
                200
        ));

        // Andesite Alloy
        ShapedRecipe alloy = new ShapedRecipe(new NamespacedKey(plugin, "recipe_andesite_alloy"), createItem(ID_ANDESITE_ALLOY, 2));
        alloy.shape("AN", "NA");
        alloy.setIngredient('A', Material.ANDESITE);
        alloy.setIngredient('N', Material.IRON_NUGGET);
        addShapedSafe(alloy);

        // Shaft
        ShapedRecipe shaft = new ShapedRecipe(new NamespacedKey(plugin, "recipe_shaft"), createBlockItem(KineticBlockType.SHAFT, 8));
        shaft.shape("A", "A");
        shaft.setIngredient('A', Material.ANDESITE);
        addShapedSafe(shaft);

        // Cogwheel & Large Cogwheel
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

        // Water Wheel & Hand Crank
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

        // Wrench & Engineer's Goggles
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

        // Gearbox, Millstone, Mechanical Press, Depot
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

        ShapedRecipe depot = new ShapedRecipe(new NamespacedKey(plugin, "recipe_depot"), createBlockItem(KineticBlockType.DEPOT, 1));
        depot.shape(" A ", " P ");
        depot.setIngredient('A', Material.ANDESITE);
        depot.setIngredient('P', Material.OAK_PLANKS);
        addShapedSafe(depot);
    }

    private void addShapedSafe(ShapedRecipe recipe) {
        Bukkit.removeRecipe(recipe.getKey());
        Bukkit.addRecipe(recipe);
    }

    private void addFurnaceSafe(FurnaceRecipe recipe) {
        Bukkit.removeRecipe(recipe.getKey());
        Bukkit.addRecipe(recipe);
    }
}
