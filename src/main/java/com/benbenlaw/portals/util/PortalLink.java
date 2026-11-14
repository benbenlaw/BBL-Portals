package com.benbenlaw.portals.util;

import com.benbenlaw.portals.Portals;
import com.benbenlaw.portals.block.CustomPortalBlock;
import com.benbenlaw.portals.block.PortalTextures;
import com.benbenlaw.portals.block.PortalsBlocks;
import com.benbenlaw.portals.event.PortalEvent;
import com.benbenlaw.portals.event.PortalIgniteEvent;
import com.benbenlaw.portals.event.PortalPreIgniteEvent;
import com.benbenlaw.portals.event.PortalSoundEvent;
import com.benbenlaw.portals.portal.frame.PortalFrameTester;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.function.Consumer;
import java.util.function.Supplier;

public class PortalLink {

    public Identifier block;

    public PortalIgnitionSource portalIgnitionSource = PortalIgnitionSource.FIRE;

    public Supplier<CustomPortalBlock> portalBlock = PortalsBlocks.CUSTOM_PORTAL;

    public PortalTextures portalTexture = PortalTextures.DEFAULT;

    public Identifier dimID;

    public Identifier returnDimID = Identifier.withDefaultNamespace("overworld");

    public boolean onlyIgnitableInReturnDim = false;

    public boolean showParticles = true;

    public boolean showInJEI = true;

    public boolean retainPortalSize = false;

    /** Ticks a player must stand in the portal before teleporting, or -1 to use the vanilla portal delay game rules */
    public int timeInPortalBeforeTeleportation = -1;

    /** Whether a player has to be riding an entity to travel through the portal */
    public boolean requiresMount = false;

    /** Entity type the player has to be riding, or null for any entity. Only used with requiresMount */
    public Identifier requiredMount;

    public int colorID;

    /** Tint of the portal in the destination dimension (the return portal), or null to use the same tint as colorID */
    public Integer returnColorID;

    public int forcedWidth, forcedHeight;

    public Integer portalSearchYBottom, portalSearchYTop;

    public Integer returnPortalSearchYBottom, returnPortalSearchYTop;

    public Identifier portalFrameTester = Portals.VANILLAPORTAL_FRAMETESTER;

    private Consumer<Entity> postTPEvent;

    private final PortalEvent<Entity, ShouldTeleport> beforeTPEvent = new PortalEvent<>(ShouldTeleport.CONTINUE_TP);

    private final PortalEvent<Player, PortalSoundEvent> inPortalAmbienceEvent = new PortalEvent<>();

    private final PortalEvent<Player, PortalSoundEvent> postTpPortalAmbienceEvent = new PortalEvent<>();

    private PortalIgniteEvent portalIgniteEvent = (player, world, portalPos, framePos, portalIgnitionSource) -> {};

    private PortalPreIgniteEvent portalPreIgniteEvent = (player, world, portalPos, framePos, portalIgnitionSource) -> true;

    public PortalLink() {}

    public PortalLink(Identifier blockID, Identifier dimID, int colorID) {
        this.block = blockID;
        this.dimID = dimID;
        this.colorID = colorID;
    }

    public CustomPortalBlock getPortalBlock() {
        return portalBlock.get();
    }

    public void setPortalBlock(Supplier<CustomPortalBlock> block) {
        this.portalBlock = block;
    }

    public boolean doesIgnitionMatch(PortalIgnitionSource attemptedSource) {
        return portalIgnitionSource.sourceType == attemptedSource.sourceType && portalIgnitionSource.ignitionSourceID.equals(
            attemptedSource.ignitionSourceID
        );
    }

    public boolean canLightInDim(Identifier dim) {
        if (!onlyIgnitableInReturnDim)
            return true;
        return dim.equals(returnDimID) || dim.equals(dimID);
    }

    /**
     * Whether the entity that entered the portal is allowed through. A riding player never enters a portal themselves,
     * their mount does and carries them along, so with a mount requirement only mounts carrying a player may pass.
     */
    public boolean meetsTravelRequirements(Entity entity) {
        if (!requiresMount)
            return true;
        if (entity instanceof Player || !entity.hasPassenger(passenger -> passenger instanceof Player))
            return false;
        return requiredMount == null || requiredMount.equals(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
    }

    public Component getTravelRequirementMessage() {
        if (requiredMount != null) {
            return Component.translatable(
                "portals.message.requires_mount_type",
                BuiltInRegistries.ENTITY_TYPE.getValue(requiredMount).getDescription()
            );
        }
        return Component.translatable("portals.message.requires_mount");
    }

    public PortalEvent<Entity, ShouldTeleport> getBeforeTPEvent() {
        return beforeTPEvent;
    }

    public PortalEvent<Player, PortalSoundEvent> getInPortalAmbienceEvent() {
        return inPortalAmbienceEvent;
    }

    public PortalEvent<Player, PortalSoundEvent> getPostTpPortalAmbienceEvent() {
        return postTpPortalAmbienceEvent;
    }

    public void setPostTPEvent(Consumer<Entity> event) {
        postTPEvent = event;
    }

    public void executePostTPEvent(Entity entity) {
        if (postTPEvent != null)
            postTPEvent.accept(entity);
    }

    public PortalIgniteEvent getPortalIgniteEvent() {
        return portalIgniteEvent;
    }

    public void setPortalIgniteEvent(PortalIgniteEvent portalIgniteEvent) {
        this.portalIgniteEvent = portalIgniteEvent;
    }

    public PortalPreIgniteEvent getPortalPreIgniteEvent() {
        return portalPreIgniteEvent;
    }

    public void setPortalPreIgniteEvent(PortalPreIgniteEvent portalPreIgniteEvent) {
        this.portalPreIgniteEvent = portalPreIgniteEvent;
    }

    public PortalFrameTester.PortalFrameTesterFactory getFrameTester() {
        return CustomPortalApiRegistry.getPortalFrameTester(portalFrameTester);
    }

    public int getTintColor() {
        return colorID;
    }

    /** Tint of this portal when it is standing in the given dimension */
    public int getTintColor(Identifier dimension) {
        if (returnColorID != null && dimension != null && dimension.equals(dimID))
            return returnColorID;
        return colorID;
    }

    public boolean showParticles() {
        return showParticles;
    }

    public Identifier fromDimension() {
        return dimID;
    }

    public Identifier toDimension() {
        return returnDimID;
    }

}