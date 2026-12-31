package com.thefarawaydev.ergon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.thefarawaydev.ergon.content.CondenserBlockEntity;
import com.thefarawaydev.ergon.content.CoreItem;
import com.thefarawaydev.ergon.content.FabricatorBlockEntity;
import com.thefarawaydev.ergon.content.MachineBlock;
import com.thefarawaydev.ergon.content.MachineBlockEntity;
import com.thefarawaydev.ergon.content.ReactorBlockEntity;
import com.thefarawaydev.ergon.content.ScannerBlockEntity;
import com.thefarawaydev.ergon.content.SynthesizerBlockEntity;
import com.thefarawaydev.ergon.pattern.CoreData;
import com.thefarawaydev.ergon.pattern.Pattern;
import com.thefarawaydev.ergon.pattern.Product;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
//#if MC>=12001
//$$ import com.mojang.math.Axis;
//$$ import net.minecraft.world.item.ItemDisplayContext;
//#else
import com.mojang.math.Vector3f;
import net.minecraft.client.renderer.block.model.ItemTransforms;
//#endif

/** Floats the product, cores or sample inside a machine; it turns while the machine runs. */
public class MachineRenderer<T extends MachineBlockEntity> implements BlockEntityRenderer<T> {
    private static final int FULL_BRIGHT = 0xF000F0;

    public MachineRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(T machine, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        boolean lit = machine.getBlockState().getValue(MachineBlock.LIT);
        float time = lit ? machine.getLevel().getGameTime() % 7200 + partial : 0;
        float facing = -machine.getBlockState().getValue(MachineBlock.FACING).toYRot();
        if (machine instanceof FabricatorBlockEntity) {
            ItemStack shown = preview(machine.items.getStackInSlot(FabricatorBlockEntity.CORE));
            show(shown, pose, buffers, lit ? FULL_BRIGHT : light, facing + time * 3, 0, 0.58F + (float) Math.sin(time / 12) * 0.03F, 0.62F, 0);
        } else if (machine instanceof SynthesizerBlockEntity) {
            float apart = lit ? 0.17F + (float) Math.cos(time / 10) * 0.05F : 0.2F;
            show(machine.items.getStackInSlot(SynthesizerBlockEntity.A), pose, buffers, lit ? FULL_BRIGHT : light, facing, apart, 0.5F, 0.35F, time * 4);
            show(machine.items.getStackInSlot(SynthesizerBlockEntity.B), pose, buffers, lit ? FULL_BRIGHT : light, facing, -apart, 0.5F, 0.35F, -time * 4);
        } else if (machine instanceof CondenserBlockEntity condenser) {
            Pattern target = condenser.target();
            if (target != null) show(CoreData.of(target.id()).toStack(), pose, buffers, lit ? FULL_BRIGHT : light, facing, 0, 0.5F, 0.42F, lit ? time * 8 : 0);
        } else if (machine instanceof ReactorBlockEntity) { // up to six cores in orbit
            int count = 0, n = 0;
            for (int i = 0; i < ReactorBlockEntity.SLOTS; i++) if (!machine.items.getStackInSlot(i).isEmpty() && count < 6) count++;
            for (int i = 0; i < ReactorBlockEntity.SLOTS && n < count; i++) {
                ItemStack core = machine.items.getStackInSlot(i);
                if (!core.isEmpty()) show(core, pose, buffers, lit ? FULL_BRIGHT : light, facing + time * 3 + 360F * n++ / count, count == 1 ? 0 : 0.24F, 0.52F, 0.28F, 90);
            }
        } else if (machine instanceof ScannerBlockEntity) {
            show(machine.items.getStackInSlot(ScannerBlockEntity.SAMPLE), pose, buffers, lit ? FULL_BRIGHT : light, facing + time * 2, 0, 0.62F, 0.4F, 0);
        }
    }

    /** What a core makes, as an item: fluids show as their bucket. */
    private static ItemStack preview(ItemStack stack) {
        if (!(stack.getItem() instanceof CoreItem)) return ItemStack.EMPTY;
        Product product = CoreData.of(stack).product();
        if (product == null) return ItemStack.EMPTY;
        ItemStack out = new ItemStack(product.isFluid() ? product.asFluid().getBucket() : product.asItem());
        return out.isEmpty() || out.is(Items.AIR) ? stack : out;
    }

    private static void show(ItemStack stack, PoseStack pose, MultiBufferSource buffers, int light, float yaw, float side, float y, float scale, float spin) {
        if (stack.isEmpty()) return;
        pose.pushPose();
        pose.translate(0.5, y, 0.5);
        turn(pose, yaw);
        pose.translate(side, 0, 0);
        turn(pose, spin);
        pose.scale(scale, scale, scale);
        //#if MC>=12001
        //$$ Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, null, 0);
        //#else
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemTransforms.TransformType.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, 0);
        //#endif
        pose.popPose();
    }

    private static void turn(PoseStack pose, float degrees) {
        //#if MC>=12001
        //$$ pose.mulPose(Axis.YP.rotationDegrees(degrees));
        //#else
        pose.mulPose(Vector3f.YP.rotationDegrees(degrees));
        //#endif
    }
}
