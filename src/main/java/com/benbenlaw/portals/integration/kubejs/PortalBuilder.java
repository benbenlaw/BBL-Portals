package com.benbenlaw.portals.integration.kubejs;

import com.benbenlaw.portals.api.BiHolder;
import com.benbenlaw.portals.api.CustomPortalBuilder;
import com.benbenlaw.portals.block.CustomPortalBlock;
import com.benbenlaw.portals.block.PortalTextures;
import com.benbenlaw.portals.block.PortalsBlocks;
import com.benbenlaw.portals.event.PortalSoundEvent;
import com.benbenlaw.portals.integration.kubejs.context.PortalBlockContext;
import com.benbenlaw.portals.util.PortalIgnitionSource;
import com.benbenlaw.portals.util.ShouldTeleport;
import dev.latvian.mods.kubejs.event.KubeStartupEvent;
import dev.latvian.mods.kubejs.typings.Info;
import dev.latvian.mods.rhino.util.HideFromJS;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

public class PortalBuilder implements KubeStartupEvent {
    @HideFromJS
    public static final List<PortalMaker> createdPortals = new ArrayList<>();

    public PortalBuilder() {}

    public PortalMaker create() {
        return new PortalMaker();
    }

    @SuppressWarnings("unused")
    public static class PortalMaker {
        @HideFromJS
        public final CustomPortalBuilder builder;
        private Consumer<PortalBlockContext> randomConsumer;
        private BiHolder<? super Item, Consumer<? super Item>> itemBiHolder;

        public PortalMaker() {
            PortalBuilder.createdPortals.add(this);
            this.builder = CustomPortalBuilder.beginPortal();
        }

        @Info("The block for the portal frame")
        public PortalMaker frameBlock(Block block) {
            this.builder.frameBlock(block);
            return this;
        }

        @Info("(Optional) [Defaults to flint and steel] The item to light the portal with")
        public PortalMaker lightWithItem(Item item) {
            this.builder.lightWithItem(item);
            return this;
        }

        @Info("(Optional) [Defaults to flint and steel] The item to light the portal with")
        public PortalMaker lightWithItem(Item item, Consumer<? super Item> itemBiHolder) {
            this.builder.lightWithItem(item);
            this.itemBiHolder = new BiHolder<>(item, itemBiHolder);
            return this;
        }

        @Info("Light the portal with a fluid")
        public PortalMaker lightWithFluid(Fluid fluid) {
            this.builder.lightWithFluid(fluid);
            return this;
        }

        @Info("Light the portal with pure water")
        public PortalMaker lightWithWater() {
            this.builder.lightWithWater();
            return this;
        }

        @Info("(Optional) Set a forced size for the portal")
        public PortalMaker forcedSize(int width, int height) {
            this.builder.forcedSize(width, height);
            return this;
        }

        @Info("(Optional) Set a custom block for the portal itself using CustomPortalBlock")
        public PortalMaker customPortalBlock(Supplier<CustomPortalBlock> block) {
            this.builder.customPortalBlock(block);
            return this;
        }

        @Info("(Optional) Configure the portal's return dimension. `onlyIgniteInReturnDimension` specifies if the portal can only be ignited in the return dimension")
        public PortalMaker returnDim(Identifier dimension, boolean onlyIgniteInReturnDimension) {
            this.builder.returnDim(dimension, onlyIgniteInReturnDimension);
            return this;
        }

        @Info("(Optional) Configure the portal's return dimension.")
        public PortalMaker returnDim(Identifier dimension) {
            return returnDim(dimension, false);
        }

        @Info("(Optional) Restrict portal ignition to the Overworld. Use this if you want the portal to be ignitable only in the Overworld")
        public PortalMaker onlyLightInOverworld() {
            this.builder.onlyLightInOverworld();
            return this;
        }

        @Info("(Optional) Use the flat portal style, similar to the End Portal")
        public PortalMaker flatPortal() {
            this.builder.flatPortal();
            return this;
        }

        @Info("(Optional) Use the circle portal style, an upright ring of any diameter from 4 to 21. With forcedSize the width is the diameter")
        public PortalMaker circlePortal() {
            this.builder.circlePortal();
            return this;
        }

        @Info("Set the dimension to travel to when the portal is used")
        public PortalMaker setDestination(Identifier dimension) {
            this.builder.destDimID(dimension);
            return this;
        }

        @Info("(Optional) Set the RGB color for the portal's tint")
        public PortalMaker tint(int r, int g, int b) {
            this.builder.tintColor(r, g, b);
            return this;
        }

        @Info("(Optional) Set the RGB color for the portal's tint")
        public PortalMaker tint(int hex) {
            this.builder.tintColor(hex);
            return this;
        }

        @Info("(Optional) [Defaults to the portal's tint] Set the RGB color for the tint of the return portal, the portal in the destination dimension")
        public PortalMaker returnTint(int r, int g, int b) {
            this.builder.returnTintColor(r, g, b);
            return this;
        }

        @Info("(Optional) [Defaults to the portal's tint] Set the RGB color for the tint of the return portal, the portal in the destination dimension")
        public PortalMaker returnTint(int hex) {
            this.builder.returnTintColor(hex);
            return this;
        }

//        public PortalMaker generateAndSet(String name, Identifier dimension) {
//            InfiniverseAPI.get().getOrCreateLevel(
//                    Minecraft.getInstance().level.getServer(),
//                    ResourceKey.create(Registries.DIMENSION, dimension,
//                            () -> create)
//            );
//            return this;
//        }

        @Info("(Optional) Set the RGB color for the portal's tint")
        public PortalMaker tintColor(int r, int g, int b) {
            this.builder.tintColor(r, g, b);
            return this;
        }

        @Info("(Optional) Custom ignition source by the namespace and path (as in mod_id:some_source)")
        public PortalMaker customIgnitionSource(Identifier source) {
            this.builder.customIgnitionSource(source);
            return this;
        }

        @Info("(Optional) Custom ignition source by PortalIgnitionSource")
        public PortalMaker customIgnitionSource(PortalIgnitionSource source) {
            this.builder.customIgnitionSource(source);
            return this;
        }

        @Info("(Optional) Event handling before the entity gets teleported")
        public PortalMaker beforeTeleportation(Function<Entity, ShouldTeleport> entity) {
            this.builder.registerBeforeTPEvent(entity);
            return this;
        }

        @Info("(Optional) Event handling after the entity gets teleported")
        public PortalMaker afterTeleportation(Consumer<Entity> entity) {
            this.builder.registerPostTPEvent(entity);
            return this;
        }

        @Info("(Optional) Create a sound from sound event data to play to the player when in the portal")
        public PortalMaker inPortalAmbienceSound(SoundEvent event, float pitch, float volume) {
            this.builder.registerInPortalAmbienceSound(player -> new PortalSoundEvent(event, pitch, volume));
            return this;
        }

        @Info("(Optional) Create a sound from sound event data to play to the player after teleportation")
        public PortalMaker afterTeleportationAmbienceSound(SoundEvent event, float pitch, float volume) {
            this.builder.registerPostTPPortalAmbience(player -> new PortalSoundEvent(event, pitch, volume));
            return this;
        }

        @Info("(Optional) On a random tick, do something (example is nether portal spawning entities)")
        public PortalMaker onRandomTick(Consumer<PortalBlockContext> context) {
            this.randomConsumer = context;
            return this;
        }

        @Info("(Optional) Choose a portal texture values include default, nether and molten")
        public PortalMaker portalTexture(String texture) {
            this.builder.portalTexture(PortalTextures.valueOf(texture.toUpperCase()));
            return this;
        }

        @Info("(Optional) Whether the portal shows particles, default true")
        public PortalMaker showParticles(Boolean showParticles) {
            this.builder.showParticles(showParticles);
            return this;
        }

        @Info("(Optional) Whether the portal shows in JEI, default true")
        public PortalMaker showInJEI(Boolean showInJEI) {
            this.builder.showInJEI(showInJEI);
            return this;
        }

        @Info("(Optional) Whether the portal generated on the other side is built the same size as the portal that was entered, default false")
        public PortalMaker retainPortalSize(boolean retainPortalSize) {
            this.builder.retainPortalSize(retainPortalSize);
            return this;
        }

        @Info("(Optional) How many ticks a player must stand in the portal before being teleported, defaults to the vanilla portal delay game rules")
        public PortalMaker timeInPortalBeforeTeleportation(int ticks) {
            this.builder.timeInPortalBeforeTeleportation(ticks);
            return this;
        }

        @Info("(Optional) Players can only travel through the portal while riding an entity, any entity will do")
        public PortalMaker requireMount() {
            this.builder.requireMount();
            return this;
        }

        @Info("(Optional) Players can only travel through the portal while riding the given entity type (as in minecraft:horse)")
        public PortalMaker requireMount(Identifier entityType) {
            this.builder.requireMount(entityType);
            return this;
        }

        @HideFromJS
        public void register() {
            //this.builder.customPortalBlock(() -> PortalsBlocks.CUSTOM_PORTAL.get().withConsumer(this.randomConsumer));
            this.builder.registerPortal();
        }
    }
}

