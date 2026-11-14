package com.benbenlaw.portals.integration.jei;

import com.benbenlaw.portals.Portals;
import com.benbenlaw.portals.block.CustomPortalBlock;
import com.benbenlaw.portals.portal.frame.CirclePortalAreaHelper;
import com.benbenlaw.portals.portal.frame.PortalFrameTester;
import com.benbenlaw.portals.util.CustomPortalApiRegistry;
import com.benbenlaw.portals.util.PortalLink;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@JeiPlugin
public class JEIPortalsPlugin implements IModPlugin {

    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath(Portals.MOD_ID, "jei_plugin");
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(PortalCategory.RECIPE_TYPE, new ItemStack(Items.OBSIDIAN));
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper guiHelper = registration.getJeiHelpers().getGuiHelper();

        registration.addRecipeCategories(new PortalCategory(guiHelper));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        List<PortalRecipe> recipes = new ArrayList<>();

        for (PortalLink link : CustomPortalApiRegistry.getAllPortalLinks()) {

            if (!link.showInJEI) continue;

            int width = link.forcedWidth != 0 ? link.forcedWidth  + 2 : 4;
            int height = link.forcedHeight != 0 ? link.forcedHeight  + 2 : 5;

            if (Objects.equals(link.portalFrameTester, Identifier.fromNamespaceAndPath(Portals.MOD_ID, "flat"))) {
                width = link.forcedWidth != 0 ? link.forcedWidth + 2 : 5;
                height = link.forcedHeight != 0 ? link.forcedHeight + 2 : 5;
            }

            if (Objects.equals(link.portalFrameTester, Portals.CIRCLEPORTAL_FRAMETESTER)) {
                width = (link.forcedWidth != 0 ? link.forcedWidth : CirclePortalAreaHelper.DEFAULT_DIAMETER) + 2;
                height = width;
            }

            recipes.add(new PortalRecipe(
                    link.returnDimID,
                    link.dimID,
                    width,
                    height,
                    BuiltInRegistries.BLOCK.getValue(link.block).defaultBlockState(),
                    link.portalBlock.get().defaultBlockState().setValue(CustomPortalBlock.PORTAL_TEXTURES, link.portalTexture),
                    link.portalFrameTester,
                    link.portalIgnitionSource,
                    link.getTintColor(),
                    link.timeInPortalBeforeTeleportation,
                    link.retainPortalSize,
                    link.onlyIgnitableInReturnDim,
                    link.requiresMount,
                    link.requiredMount
            ));
        }
        registration.addRecipes(PortalCategory.RECIPE_TYPE, recipes);

    }
}
