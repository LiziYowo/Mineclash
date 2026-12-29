package org.liziyowo.mineclash.card;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.api.HandPartner;

import java.util.List;

/** A single interpretation of the selected slot for the HUD, the preview and the server. */
public record CardPlay(ResourceLocation requested, ResourceLocation face, CardDefinition action,
                       CardDefinition shown, boolean charged, boolean evolved, boolean skill, int cost) {
    public static @Nullable CardPlay resolve(Player player, ResourceLocation id, int slot, int cycles,
                                             @Nullable ResourceLocation previous) {
        CardDefinition selected=CardDefinitions.cardOrNull(id);
        if (selected==null || slot<0) return null;
        boolean ready=CardDeckRules.slotType(player,slot).evolutionCapable()
                && selected.evolution().map(e -> cycles>=e.cycles()).orElse(false);
        boolean mirror=HandPartner.mirror(id);
        ResourceLocation face=mirror?previous:id;
        if (face==null || mirror && HandPartner.mirror(face))return null;
        CardDefinition shown=CardDefinitions.cardOrNull(face);
        if (shown==null) return null;
        var partner=HandPartner.card(id);
        boolean skill=!mirror && partner!=null && partner.skillCost()>0 && player.isShiftKeyDown();
        return new CardPlay(id,face,selected,shown,ready,ready&&shown.evolution().isPresent(),skill,
                mirror?shown.elixirCost()+1:skill?partner.skillCost():shown.elixirCost());
    }
    public boolean mirror(){return !requested.equals(face);}
    public List<CardDeploymentGroup> groups(){
        return evolved ? shown.evolution().flatMap(CardEvolution::deploy).orElse(shown.deployment()) : shown.deployment();
    }
    public boolean eligible(Player p,int slot){
        return action.evolution().isPresent() && CardDeckRules.slotType(p,slot).evolutionCapable();
    }
}
