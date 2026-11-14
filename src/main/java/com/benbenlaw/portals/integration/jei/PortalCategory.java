package com.benbenlaw.portals.integration.jei;

import com.benbenlaw.portals.Portals;
import com.benbenlaw.portals.client.render.PortalPreviewRenderState;
import com.benbenlaw.portals.client.render.PortalPreviewRenderer;
import com.benbenlaw.portals.mixin.client.GuiGraphicsExtractorAccessor;
import com.benbenlaw.portals.util.PortalIgnitionSource;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector2f;

import java.util.*;

public class PortalCategory implements IRecipeCategory<PortalRecipe> {

    public final static Identifier TEXTURE = Portals.identifier("textures/gui/jei_portal_category.png");
    static final IRecipeType<PortalRecipe> RECIPE_TYPE = IRecipeType.create(Portals.MOD_ID, "portal_category", PortalRecipe.class);

    private static final int PREVIEW_LEFT = 10;
    private static final int PREVIEW_TOP = 20;
    private static final int PREVIEW_RIGHT = 130;
    private static final int PREVIEW_BOTTOM = 100;
    private static final float PREVIEW_SCALE = 60.0f;

    private static final Map<Identifier, PortalPreviewRenderer> RENDERERS = new HashMap<>();

    private final int height = 100;
    private final int width = 140;
    private final IDrawable icon;

    public PortalCategory(IGuiHelper helper) {
        this.icon = helper.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(Blocks.OBSIDIAN.asItem()));
    }

    @Override
    public IRecipeType<PortalRecipe> getRecipeType() {
        return RECIPE_TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("category.portals.portal_recipe");
    }

    @Override
    public int getWidth() {
        return width;
    }

    @Override
    public int getHeight() {
        return height;
    }

    @Override
    public @Nullable IDrawable getIcon() {
        return icon;
    }

    @Override
    public @org.jspecify.annotations.Nullable Identifier getIdentifier(PortalRecipe recipe) {
        String fromDim = recipe.fromDimension().toString().replace(':', '_');
        String toDim = recipe.toDimension().toString().replace(':', '_');
        String frame = BuiltInRegistries.BLOCK.getKey(recipe.portalFrame().getBlock()).toString().replace(':', '_');

        return Identifier.parse(fromDim + "_" + toDim + "_" + frame);
    }


    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, PortalRecipe recipe, IFocusGroup iFocusGroup) {

        PortalIgnitionSource ignitionSource = recipe.ignitionSource();
        PortalIgnitionSource.SourceType sourceType = ignitionSource.sourceType;

        if (sourceType == PortalIgnitionSource.SourceType.USEITEM) {
            ItemStack litItem = ignitionSource.getIgnetionItemStack();
            builder.addSlot(RecipeIngredientRole.RENDER_ONLY,44 ,1).add(litItem).addRichTooltipCallback(
                    (recipeSlotView, tooltip) -> {
                        tooltip.add(Component.translatable("portals.jei.tooltip.item_ignition"));
                    }
            );
        }

        if (sourceType == PortalIgnitionSource.SourceType.FLUID) {
            ItemStack litItem = ignitionSource.getFluidIgnitionAsBucket();
            builder.addSlot(RecipeIngredientRole.RENDER_ONLY,44 ,1).add(litItem).addRichTooltipCallback(
                    (recipeSlotView, tooltip) -> {
                        tooltip.add(Component.translatable("portals.jei.tooltip.fluid_ignition"));
                    }
            );
        }

        if (sourceType == PortalIgnitionSource.SourceType.BLOCKPLACED) {
            ItemStack blockItem = ignitionSource.getBlockPlacedAsItemStack();
            builder.addSlot(RecipeIngredientRole.RENDER_ONLY,44 ,1).add(blockItem).addRichTooltipCallback(
                    (recipeSlotView, tooltip) -> {
                        tooltip.add(Component.translatable("portals.jei.tooltip.place_block_ignition"));
                    }
            );
        }

        builder.addSlot(RecipeIngredientRole.INPUT, 80, 1).add(recipe.portalFrame().getBlock().asItem().getDefaultInstance());

    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, PortalRecipe recipe, IRecipeSlotsView recipeSlotsView, double mouseX, double mouseY) {

        double left = PREVIEW_LEFT;
        double top = PREVIEW_TOP;
        double right = PREVIEW_RIGHT;
        double bottom = PREVIEW_BOTTOM;

        if (mouseX >= left && mouseX <= right && mouseY >= top && mouseY <= bottom) {
            String from = formatDimensionName(recipe.fromDimension());
            String to = formatDimensionName(recipe.toDimension());
            tooltip.add(Component.translatable("portals.jei.tooltip.from", from));
            tooltip.add(Component.translatable("portals.jei.tooltip.to", to));
            if (recipe.onlyLitInItsDimensions()) {
                tooltip.add(Component.translatable("portals.jei.tooltip.lit_in", from, to));
            } else {
                tooltip.add(Component.translatable("portals.jei.tooltip.lit_anywhere"));
            }

            int height = recipe.portalHeight();
            int width = recipe.portalWidth();
            tooltip.add(Component.translatable("portals.jei.tooltip.rotate", width, height));
            tooltip.add(Component.translatable("portals.jei.tooltip.corners", width, height));

            if (Objects.equals(recipe.frameTester(), Identifier.fromNamespaceAndPath(Portals.MOD_ID, "vanillanether"))) {
                tooltip.add(Component.translatable("portals.jei.tooltip.nether"));
            }

            if (Objects.equals(recipe.frameTester(), Identifier.fromNamespaceAndPath(Portals.MOD_ID, "flat"))) {
                tooltip.add(Component.translatable("portals.jei.tooltip.flat"));
            }

            if (Objects.equals(recipe.frameTester(), Portals.CIRCLEPORTAL_FRAMETESTER)) {
                tooltip.add(Component.translatable("portals.jei.tooltip.circle"));
            }

            // negative means the portal uses the vanilla portal delay game rules
            if (recipe.timeInPortal() >= 0) {
                tooltip.add(Component.translatable("portals.jei.tooltip.travel_time", recipe.timeInPortal()));
            } else {
                tooltip.add(Component.translatable("portals.jei.tooltip.travel_time_default"));
            }

            if (recipe.requiresMount()) {
                if (recipe.requiredMount() != null) {
                    tooltip.add(Component.translatable(
                            "portals.jei.tooltip.requires_mount_type",
                            BuiltInRegistries.ENTITY_TYPE.getValue(recipe.requiredMount()).getDescription()
                    ));
                } else {
                    tooltip.add(Component.translatable("portals.jei.tooltip.requires_mount"));
                }
            }

            if (recipe.retainsSize()) {
                tooltip.add(Component.translatable("portals.jei.tooltip.retains_size"));
            }
        }
    }

    // minecraft:the_nether -> The Nether
    private static String formatDimensionName(Identifier dimension) {
        if (dimension == null) return "Unknown";

        StringBuilder formatted = new StringBuilder();
        for (String word : dimension.getPath().split("[_/]")) {
            if (word.isEmpty()) continue;
            if (!formatted.isEmpty()) formatted.append(' ');
            formatted.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return formatted.toString();
    }

    @Override
    public void draw(PortalRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphicsExtractor guiGraphics, double mouseX, double mouseY) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null)
            return;

        guiGraphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, 0, 0, 0, 0, width, height, width, height);

        Vector2f min = guiGraphics.pose().transformPosition(new Vector2f(PREVIEW_LEFT, PREVIEW_TOP));
        Vector2f max = guiGraphics.pose().transformPosition(new Vector2f(PREVIEW_RIGHT, PREVIEW_BOTTOM));

        float rotation = (System.currentTimeMillis() % 10000L) / 10000.0F * 360.0F;
        boolean flat = Objects.equals(recipe.frameTester(), Portals.FLATPORTAL_FRAMETESTER);

        PortalPreviewRenderState state = new PortalPreviewRenderState(
                recipe.portalFrame(),
                recipe.portalBlock(),
                recipe.portalWidth(),
                recipe.portalHeight(),
                flat,
                Objects.equals(recipe.frameTester(), Portals.CIRCLEPORTAL_FRAMETESTER),
                recipe.tintColor(),
                rotation,
                PREVIEW_SCALE,
                Math.round(min.x), Math.round(min.y), Math.round(max.x), Math.round(max.y)
        );

        PortalPreviewRenderer renderer = RENDERERS.computeIfAbsent(
                getIdentifier(recipe),
                id -> new PortalPreviewRenderer(mc.renderBuffers().bufferSource())
        );

        GuiRenderState guiRenderState = ((GuiGraphicsExtractorAccessor) guiGraphics).getGuiRenderState();
        renderer.prepare(state, guiRenderState, mc.getWindow().getGuiScale());
    }
}
