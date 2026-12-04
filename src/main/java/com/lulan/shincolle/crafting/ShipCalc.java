package com.lulan.shincolle.crafting;

import com.lulan.shincolle.handler.ConfigHandler;
import com.lulan.shincolle.init.ModItems;
import com.lulan.shincolle.reference.ID;
import com.lulan.shincolle.utility.CalcHelper;
import com.lulan.shincolle.utility.LogHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Ship roll calculator for shipyard construction.
 * <p>
 * Roll system:
 * 1. rollShipType() - determines ship class via normal distribution
 * 2. getBuildResultShip() - creates spawn egg ItemStack with material NBT
 */
public class ShipCalc {

    /**
     * Roll tables: {shipClassId, materialMean, modifiedMaterialType}
     */
    private static final List<int[]> SHIP_SMALL = new ArrayList<>();
    private static final List<int[]> SHIP_LARGE = new ArrayList<>();

    static {
        // [PORT] 1.10.2 -> 1.20.1: keep legacy build tables (abyss-first construction)
        // Small build (from small shipyard spawn eggs)
        SHIP_SMALL.add(new int[]{ID.ShipClass.DDI, 80, 0});
        SHIP_SMALL.add(new int[]{ID.ShipClass.DDRO, 90, 0});
        SHIP_SMALL.add(new int[]{ID.ShipClass.DDHA, 100, 0});
        SHIP_SMALL.add(new int[]{ID.ShipClass.DDNI, 110, 0});
        SHIP_SMALL.add(new int[]{ID.ShipClass.APWA, 120, 1});
        SHIP_SMALL.add(new int[]{ID.ShipClass.SSKA, 140, 2});
        SHIP_SMALL.add(new int[]{ID.ShipClass.SSYO, 160, 2});
        SHIP_SMALL.add(new int[]{ID.ShipClass.SSSO, 180, 2});
        SHIP_SMALL.add(new int[]{ID.ShipClass.CARI, 200, 2});
        SHIP_SMALL.add(new int[]{ID.ShipClass.CANE, 256, 2});

        // Large build (from large shipyard spawn eggs)
        SHIP_LARGE.add(new int[]{ID.ShipClass.DDHime, 500, 0});
        SHIP_LARGE.add(new int[]{ID.ShipClass.CVWO, 650, 3});
        SHIP_LARGE.add(new int[]{ID.ShipClass.BBTA, 800, 2});
        SHIP_LARGE.add(new int[]{ID.ShipClass.BBRU, 800, 2});
        SHIP_LARGE.add(new int[]{ID.ShipClass.CAHime, 2000, 2});
        SHIP_LARGE.add(new int[]{ID.ShipClass.NorthernHime, 2600, 1});
        SHIP_LARGE.add(new int[]{ID.ShipClass.SSNH, 2600, 2});
        SHIP_LARGE.add(new int[]{ID.ShipClass.IsolatedHime, 2700, 1});
        SHIP_LARGE.add(new int[]{ID.ShipClass.HarbourHime, 2800, 1});
        SHIP_LARGE.add(new int[]{ID.ShipClass.AirfieldHime, 3000, 1});
        SHIP_LARGE.add(new int[]{ID.ShipClass.CVHime, 3000, 3});
        SHIP_LARGE.add(new int[]{ID.ShipClass.SSHime, 3500, 2});
        SHIP_LARGE.add(new int[]{ID.ShipClass.BBRE, 3800, 2});
        SHIP_LARGE.add(new int[]{ID.ShipClass.BBHime, 4600, 2});
        SHIP_LARGE.add(new int[]{ID.ShipClass.MidwayHime, 4800, 1});
        SHIP_LARGE.add(new int[]{ID.ShipClass.CVWD, 5000, 3});
    }

    /**
     * Roll ship type by material amounts.
     *
     * @param buildType 0=small, 1=large
     * @param matAmount material amounts {grudge, abyssium, ammo, polymetal}
     * @return ship class ID
     */
    public static int rollShipType(int buildType, int[] matAmount, RandomSource random) {
        List<int[]> shipList = buildType == 0 ? SHIP_SMALL : SHIP_LARGE;
        int totalMats = matAmount[0] + matAmount[1] + matAmount[2] + matAmount[3];

        Map<Integer, Float> probList = new HashMap<>();

        for (int[] entry : shipList) {
            int meanNew;
            if (entry[2] >= 0 && entry[2] <= 3) {
                meanNew = entry[1] - matAmount[entry[2]];
            } else {
                meanNew = entry[1];
            }

            int meanDist = Mth.abs(totalMats - meanNew);

            // Scale small build to large resolution
            if (buildType == 0) {
                meanDist = (int) (meanDist * 15.625F);
            }

            float prob = CalcHelper.getNormDist(meanDist);
            probList.put(entry[0], prob);
            LogHelper.debug("DEBUG: roll ship type: ID " + entry[0] +
                    " MEAN(ORG) " + entry[1] + " MEAN(NEW) " + meanNew +
                    " MD " + meanDist + " PR " + prob);
        }

        // Weighted roll
        float totalProb = 0F;
        for (float p : probList.values())
            totalProb += p;
        if (totalProb <= 0F)
            return ID.ShipClass.DDI;

        float roll = random.nextFloat() * totalProb;
        float sumProb = 0.0125F;

        for (Map.Entry<Integer, Float> entry : probList.entrySet()) {
            sumProb += entry.getValue();
            if (sumProb > roll) {
                LogHelper.debug("DEBUG: roll ship type: result=" + entry.getKey());
                return entry.getKey();
            }
        }

        return ID.ShipClass.DDI;
    }

    /**
     * Roll a complete ship result: determine type and create spawn egg.
     *
     * @param matAmount material amounts {grudge, abyssium, ammo, polymetal}
     * @param buildType 0=small, 1=large
     * @param random    random source
     * @return spawn egg with rolled ship class in NBT
     */
    public static ItemStack rollShip(int[] matAmount, int buildType, RandomSource random) {
        int shipClass = rollShipType(buildType, matAmount, random);

        ItemStack egg = new ItemStack(ModItems.SHIP_SPAWN_EGG.get());
        CompoundTag tag = new CompoundTag();
        tag.putInt("ShipClass", shipClass);
        tag.putByte("BuildType", (byte) buildType);
        tag.putInt("Grudge", matAmount[0]);
        tag.putInt("Abyssium", matAmount[1]);
        tag.putInt("Ammo", matAmount[2]);
        tag.putInt("Polymetal", matAmount[3]);
        egg.setTag(tag);
        return egg;
    }

    /**
     * Get kaitai (disassembly) items for a ship class (legacy ShipCalc.getKaitaiItems).
     * Returns 4 ItemStacks: grudge, abyssium, ammo, polymetal. Large ships give resource
     * blocks and ammo containers; small ships give plain items.
     */
    public static ItemStack[] getKaitaiItems(int shipClass) {
        RandomSource rand = RandomSource.create();
        int small = ConfigHandler.recycleSmall();
        int large = ConfigHandler.recycleLarge();

        switch (shipClass) {
            case -2: // primary egg
                return kaitaiItems(10 + rand.nextInt(8), 10 + rand.nextInt(8), 10 + rand.nextInt(8), 10 + rand.nextInt(8), false);
            case -1: // advanced egg
                return kaitaiItems(90 + rand.nextInt(8), 90 + rand.nextInt(8), 90 + rand.nextInt(8), 90 + rand.nextInt(8), false);
            case ID.ShipClass.DDI, ID.ShipClass.DDRO, ID.ShipClass.DDHA, ID.ShipClass.DDNI, ID.ShipClass.CLHO,
                 ID.ShipClass.CLHE, ID.ShipClass.CLTO, ID.ShipClass.CLTSU, ID.ShipClass.CLTCHI, ID.ShipClass.CARI,
                 ID.ShipClass.CANE, ID.ShipClass.CVLNU, ID.ShipClass.APWA, ID.ShipClass.SSKA, ID.ShipClass.SSYO,
                 ID.ShipClass.SSSO:
                return kaitaiItems(12 + rand.nextInt(8), 12 + rand.nextInt(8), 12 + rand.nextInt(8), 12 + rand.nextInt(8), false);
            case ID.ShipClass.SSU511, ID.ShipClass.SSRo500, ID.ShipClass.DDAkatsuki, ID.ShipClass.DDHibiki,
                 ID.ShipClass.DDIkazuchi, ID.ShipClass.DDInazuma, ID.ShipClass.DDShimakaze, ID.ShipClass.Raiden: {
                int range = (int) (small * 0.25F) + 1;
                return kaitaiItems(small + rand.nextInt(range), small + rand.nextInt(range),
                        small + rand.nextInt(range), small + rand.nextInt(range), false);
            }
            case ID.ShipClass.CAAtago, ID.ShipClass.CATakao, ID.ShipClass.CLTenryuu, ID.ShipClass.CLTatsuta: {
                int range = (int) (large * 0.25F) + 1;
                return kaitaiItems(large + rand.nextInt(range), large + rand.nextInt(range),
                        large + rand.nextInt(range), large + rand.nextInt(range), true);
            }
            case ID.ShipClass.BBKongou, ID.ShipClass.BBHiei, ID.ShipClass.BBHaruna, ID.ShipClass.BBKirishima,
                 ID.ShipClass.BBNagato, ID.ShipClass.BBYamato, ID.ShipClass.CVKaga, ID.ShipClass.CVAkagi:
                return kaitaiItems(large + rand.nextInt(large + 1), large + rand.nextInt(large + 1),
                        large + rand.nextInt(large + 1), large + rand.nextInt(large + 1), true);
            default:
                break;
        }

        // classes added after the legacy table: keep the small / large split
        if (!isLargeShip(shipClass)) {
            return kaitaiItems(12 + rand.nextInt(8), 12 + rand.nextInt(8), 12 + rand.nextInt(8), 12 + rand.nextInt(8), false);
        }
        // large abyssal ships: 10~12 resource blocks (easy mode: 1) to prevent resource dupe
        if (ConfigHandler.easyMode()) {
            return kaitaiItems(1, 1, 1, 1, true);
        }
        return kaitaiItems(10 + rand.nextInt(3), 10 + rand.nextInt(3), 10 + rand.nextInt(3), 10 + rand.nextInt(3), true);
    }

    private static ItemStack[] kaitaiItems(int grudge, int abyssium, int ammo, int polymetal, boolean blocks) {
        if (blocks) {
            return new ItemStack[] {
                    new ItemStack(ModItems.GRUDGE_BLOCK_ITEM.get(), grudge),
                    new ItemStack(ModItems.ABYSSIUM_BLOCK_ITEM.get(), abyssium),
                    new ItemStack(ModItems.AMMO_1.get(), ammo),
                    new ItemStack(ModItems.POLYMETAL_BLOCK_ITEM.get(), polymetal)
            };
        }
        return new ItemStack[] {
                new ItemStack(ModItems.GRUDGE.get(), grudge),
                new ItemStack(ModItems.ABYSS_METAL.get(), abyssium),
                new ItemStack(ModItems.AMMO.get(), ammo),
                new ItemStack(ModItems.POLYMETAL_NODULE.get(), polymetal)
        };
    }

    /**
     * Check if ship class is a large ship type
     */
    private static boolean isLargeShip(int shipClass) {
        return switch (shipClass) {
            // Abyssal small ships (destroyers, light cruisers, cruisers, light carrier,
            // transport, subs)
            // Friendly small ships (DD, SS)
            // Friendly light/heavy cruisers (in small construction table)
            // Abyssal destroyers (later additions)
            case ID.ShipClass.DDI, ID.ShipClass.DDRO, ID.ShipClass.DDHA, ID.ShipClass.DDNI, ID.ShipClass.CLHO,
                 ID.ShipClass.CLHE, ID.ShipClass.CLTO, ID.ShipClass.CLTSU, ID.ShipClass.CLTCHI, ID.ShipClass.CARI,
                 ID.ShipClass.CANE, ID.ShipClass.CVLNU, ID.ShipClass.APWA, ID.ShipClass.SSKA, ID.ShipClass.SSYO,
                 ID.ShipClass.SSSO, ID.ShipClass.DDShimakaze, ID.ShipClass.DDAkatsuki, ID.ShipClass.DDHibiki,
                 ID.ShipClass.DDIkazuchi, ID.ShipClass.DDInazuma, ID.ShipClass.SSU511, ID.ShipClass.SSRo500,
                 ID.ShipClass.Raiden, ID.ShipClass.CLTenryuu, ID.ShipClass.CLTatsuta, ID.ShipClass.CAAtago,
                 ID.ShipClass.CATakao, ID.ShipClass.DDNA, ID.ShipClass.DDAH -> false;
            // Everything else is large: BB, CV, CL, CA (friendly), all himes/bosses/demons
            default -> true;
        };
    }
}
