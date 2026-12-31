package com.thefarawaydev.ergon.pattern;

import com.thefarawaydev.ergon.Compat;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * What a core can fabricate, after its JSON has been matched against the items that are actually installed.
 *
 * @param literalName fixed display name from the JSON, or null to use the translation key
 * @param product     what it makes; null for Blank and unscanned Protean Cores
 * @param parentA     both null when the pattern isn't synthesized
 * @param condense    how many of the product the Core Condenser needs (buckets/4 for fluids); 0 if it can't be condensed
 * @param foundation  items that turn a Blank Core into this pattern at a crafting table; empty if it can't be crafted
 */
public record Pattern(ResourceLocation id, @Nullable String literalName, Tier tier, int primary, int accent, int style,
                    @Nullable Product product, int ticks, @Nullable ResourceLocation parentA, @Nullable ResourceLocation parentB,
                    float chance, List<Item> foundation, int condense) {
    public static final ResourceLocation BLANK = Compat.id("blank");
    public static final ResourceLocation PROTEAN = Compat.id("protean");

    public Component name() {
        return literalName != null ? Compat.text(literalName) : Compat.tr("pattern." + id.getNamespace() + "." + id.getPath());
    }

    public boolean isProtean() {
        return id.equals(PROTEAN);
    }

    public boolean madeFrom(ResourceLocation a, ResourceLocation b) {
        return parentA != null && (parentA.equals(a) && parentB.equals(b) || parentA.equals(b) && parentB.equals(a));
    }

    void write(FriendlyByteBuf buf) {
        buf.writeResourceLocation(id);
        buf.writeUtf(literalName == null ? "" : literalName);
        buf.writeByte(tier.level());
        buf.writeInt(primary);
        buf.writeInt(accent);
        buf.writeByte(style);
        buf.writeBoolean(product != null);
        if (product != null) {
            buf.writeBoolean(product.isFluid());
            buf.writeResourceLocation(product.id());
            buf.writeVarInt(product.amount());
        }
        buf.writeVarInt(ticks);
        buf.writeBoolean(parentA != null);
        if (parentA != null) {
            buf.writeResourceLocation(parentA);
            buf.writeResourceLocation(parentB);
        }
        buf.writeFloat(chance);
        buf.writeVarInt(condense);
        buf.writeVarInt(foundation.size());
        for (Item i : foundation) buf.writeResourceLocation(Compat.idOf(i));
    }

    static Pattern read(FriendlyByteBuf buf) {
        ResourceLocation id = buf.readResourceLocation();
        String name = buf.readUtf();
        Tier tier = Tier.of(buf.readByte());
        int primary = buf.readInt(), accent = buf.readInt(), style = buf.readByte();
        Product product = buf.readBoolean() ? new Product(buf.readBoolean(), buf.readResourceLocation(), buf.readVarInt()) : null;
        int ticks = buf.readVarInt();
        ResourceLocation a = null, b = null;
        if (buf.readBoolean()) {
            a = buf.readResourceLocation();
            b = buf.readResourceLocation();
        }
        float chance = buf.readFloat();
        int condense = buf.readVarInt();
        List<Item> foundation = new ArrayList<>();
        for (int n = buf.readVarInt(); n > 0; n--) {
            Item i = Compat.item(buf.readResourceLocation());
            if (i != null) foundation.add(i);
        }
        return new Pattern(id, name.isEmpty() ? null : name, tier, primary, accent, style, product, ticks, a, b, chance, foundation, condense);
    }
}
