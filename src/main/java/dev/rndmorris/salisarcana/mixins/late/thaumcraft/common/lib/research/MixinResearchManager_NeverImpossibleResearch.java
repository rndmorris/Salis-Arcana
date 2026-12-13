package dev.rndmorris.salisarcana.mixins.late.thaumcraft.common.lib.research;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import dev.rndmorris.salisarcana.SalisArcana;
import dev.rndmorris.salisarcana.lib.HexHelper;
import thaumcraft.common.lib.research.ResearchManager;
import thaumcraft.common.lib.utils.HexUtils;

@Mixin(value = ResearchManager.class, remap = false)
abstract class MixinResearchManager_NeverImpossibleResearch {

    @Definition(id = "blanks", local = @Local(type = int.class, name = "blanks"))
    @Expression("blanks > 0")
    @ModifyExpressionValue(method = "createNote", at = @At(value = "MIXINEXTRAS:EXPRESSION"))
    private static boolean betterBlankGeneration(boolean original, ItemStack is, String key, World world,
        @Local(name = "blanks") int blanks,
        @Local(name = "hexEntries") HashMap<String, ResearchManager.HexEntry> hexEntries,
        @Local(name = "hexes") HashMap<String, HexUtils.Hex> hexes) {
        if (blanks > 0) {
            salisarcana$generateBlanks(key, world, blanks, hexEntries, hexes);
        }
        // never run the original while loop by returning false
        return false;
    }

    @Unique
    private static void salisarcana$generateBlanks(String key, World world, int blanks,
        HashMap<String, ResearchManager.HexEntry> hexEntries, HashMap<String, HexUtils.Hex> hexes) {

        Set<String> grid = hexes.keySet();
        final List<HexUtils.Hex> rootNodes = new ArrayList<>(8);
        final List<String> removalCandidates = new ArrayList<>(hexes.size());

        for (final var hexesEntry : hexes.entrySet()) {
            final ResearchManager.HexEntry hexKindEntry = hexEntries.get(hexesEntry.getKey());
            if (hexKindEntry != null) {
                if (hexKindEntry.type == 1) {
                    rootNodes.add(hexesEntry.getValue());
                } else if (hexKindEntry.type == 0) {
                    removalCandidates.add(hexesEntry.getKey());
                }
            }
        }

        // shuffle the list of empty hexes and then pull from it to get candidate hexes to remove.
        // if a hex is found to be necessary to the puzzle, it will always remain necessary under the current algorithm.
        // removing from a shuffled list ensures that each candidate hex will be tried at most once.
        // compared to random indexes, this method prevents the worst cases of repeatedly retrying necessary hexes.
        Collections.shuffle(removalCandidates, world.rand);

        // loop is limited in the worst case (cannot find suitable hexes to remove) by the fact that we only try each
        // hex for removal once. removalCandidates's size goes down by one each iteration of this loop, and when it's
        // empty, the code stops trying to remove more.
        var blanksRemaining = blanks;
        while (blanksRemaining > 0) {
            if (removalCandidates.isEmpty()) {
                SalisArcana.LOG.error(
                    "Tried to remove too many blanks ({}) in research note {}! {} remaining blanks failed.",
                    blanks,
                    key,
                    blanksRemaining);
                return;
            }

            final String toRemove = removalCandidates.remove(removalCandidates.size() - 1);
            final Set<String> newGrid = new HashSet<>(grid);
            newGrid.remove(toRemove);
            // Check if all root aspect nodes would still be connected after removing this candidate.
            // This could potentially be upgraded to a true solver check, to ensure that the puzzle has a
            // valid solution given the aspects and positions, but that's probably overkill.
            if (HexHelper.allNodesConnected(newGrid, rootNodes)) {
                grid = newGrid;
                hexes.remove(toRemove);
                hexEntries.remove(toRemove);
                blanksRemaining--;
            }
        }
    }
}
