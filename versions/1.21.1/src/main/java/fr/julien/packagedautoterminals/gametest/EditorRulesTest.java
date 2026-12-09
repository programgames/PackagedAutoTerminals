package fr.julien.packagedautoterminals.gametest;

import fr.julien.packagedautoterminals.Reference;
import fr.julien.packagedautoterminals.common.EditorInventory;
import fr.julien.packagedautoterminals.menu.PatEditorMenu;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import thelm.packagedauto.item.PackagedAutoItems;
import thelm.packagedauto.recipe.CraftingPackageRecipeType;
import thelm.packagedauto.recipe.ProcessingPackageRecipeType;

@GameTestHolder(Reference.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EditorRulesTest {
    @GameTest(template="empty")
    public static void validatesGhostEditsAndKeepsExactRatios(GameTestHelper helper) {
        var inv=new EditorInventory(helper.getLevel());
        var type=ProcessingPackageRecipeType.INSTANCE;
        inv.fill(type,Map.of(0,new ItemStack(Items.IRON_INGOT,2),81,new ItemStack(Items.IRON_NUGGET)));
        helper.assertTrue(inv.changeAmount(81,10,true)==null,"Expected an exact ratio");
        helper.assertTrue(inv.getStackInSlot(0).getCount()==20,"Input did not scale with the output");
        helper.assertTrue(inv.changeAmount(0,3,true)!=null,"Expected an inexact ratio refusal");
        helper.assertTrue(inv.getStackInSlot(0).getCount()==20 && inv.getStackInSlot(81).getCount()==10,"Partial ratio write");
        inv.fill(CraftingPackageRecipeType.INSTANCE,Map.of(0,new ItemStack(Items.DIAMOND)));
        helper.assertTrue(inv.type()==type && inv.getStackInSlot(0).getCount()==20,"Disabled slot changed the draft");
        inv.fill(type,Map.of(90,new ItemStack(Items.DIAMOND)));
        helper.assertTrue(inv.getStackInSlot(0).getCount()==20,"Preview slot changed the draft");
        helper.succeed();
    }

    @GameTest(template="empty")
    public static void createsHolderEditorWithoutNetwork(GameTestHelper helper) {
        var player=FakePlayerFactory.getMinecraft(helper.getLevel());
        var menu=new PatEditorMenu(7,player.getInventory(),null,"",BlockPos.ZERO);
        helper.assertTrue(menu.holderMode && menu.stillValid(player),"Expected standalone holder editor");
        menu.holders.setItem(0,new ItemStack(PackagedAutoItems.RECIPE_HOLDER.get()));
        menu.broadcastChanges();
        helper.assertTrue(menu.recipeCount==0 && !menu.dirty,"Expected an empty holder");
        helper.succeed();
    }
}
