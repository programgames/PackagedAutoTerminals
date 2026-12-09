package fr.julien.packagedautoterminals.gametest;

import fr.julien.packagedautoterminals.Reference;
import fr.julien.packagedautoterminals.common.EditorInventory;
import fr.julien.packagedautoterminals.common.RecipeWriter;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import thelm.packagedauto.block.EncoderBlock;
import thelm.packagedauto.block.entity.EncoderBlockEntity;
import thelm.packagedauto.item.RecipeHolderItem;

@GameTestHolder(Reference.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EncoderParityTest {
    @GameTest(template = "empty")
    public static void processingHolderMatchesEncoder(GameTestHelper helper) {
        helper.setBlock(BlockPos.ZERO,EncoderBlock.INSTANCE);
        var encoder=(EncoderBlockEntity)helper.getBlockEntity(BlockPos.ZERO);
        var expected=new ItemStack(RecipeHolderItem.INSTANCE);
        encoder.getItemHandler().setStackInSlot(0,expected);
        var slots=new Int2ObjectOpenHashMap<ItemStack>();
        slots.put(0,new ItemStack(Items.IRON_INGOT,3));
        slots.put(81,new ItemStack(Items.IRON_NUGGET,27));
        encoder.patternItemHandlers[0].setRecipe(slots);
        encoder.saveRecipeList(true);

        var editor=new EditorInventory(helper.getLevel());
        slots.forEach((index,stack) -> editor.setItemDirect(index,stack));
        var actual=new ItemStack(RecipeHolderItem.INSTANCE);
        helper.assertTrue(editor.recipe()!=null,"Expected a valid processing recipe");
        helper.assertTrue(RecipeWriter.editHolder(actual,null,editor.recipe())==RecipeWriter.Outcome.CHANGED,"Expected a written holder");
        helper.assertTrue(ItemStack.isSameItemSameTags(encoder.getItemHandler().getStackInSlot(0),actual),"Holder data differs from the Encoder");
        helper.assertTrue(!editor.getStackInSlot(90).isEmpty(),"Missing package preview");
        helper.succeed();
    }
}
