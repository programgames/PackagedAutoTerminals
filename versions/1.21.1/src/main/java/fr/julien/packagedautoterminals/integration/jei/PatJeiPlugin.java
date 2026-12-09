package fr.julien.packagedautoterminals.integration.jei;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import fr.julien.packagedautoterminals.Reference;
import fr.julien.packagedautoterminals.client.PatEditorScreen;
import fr.julien.packagedautoterminals.common.EditorInventory;
import fr.julien.packagedautoterminals.menu.PatEditorMenu;
import fr.julien.packagedautoterminals.network.EditorFill;
import fr.julien.packagedautoterminals.network.PatNetwork;
import fr.julien.packagedautoterminals.registry.PatItems;
import fr.julien.packagedautoterminals.registry.PatMenus;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.transfer.*;
import mezz.jei.api.registration.*;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import thelm.packagedauto.api.PackagedAutoApi;
import thelm.packagedauto.integration.jei.PackagedAutoJEIPlugin;
import thelm.packagedauto.integration.jei.RecipeSlotsViewWrapper;

@JeiPlugin
public final class PatJeiPlugin implements IModPlugin {
    @Override public ResourceLocation getPluginUid() { return ResourceLocation.fromNamespaceAndPath(Reference.MOD_ID,"terminal"); }

    @Override public void registerRecipes(IRecipeRegistration registration) {
        registration.addItemStackInfo(new ItemStack(PatItems.TERMINAL.get()),page("terminal",1),page("terminal",2),page("terminal",3));
        registration.addItemStackInfo(new ItemStack(PatItems.WIRELESS_TERMINAL.get()),page("wireless",1),page("wireless",2));
    }

    private static Component page(String item,int index) {
        return Component.translatable("jei.packagedautoterminals."+item+"."+index);
    }

    @Override public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addUniversalRecipeTransferHandler(new Transfer(registration.getTransferHelper()));
    }

    private record Transfer(IRecipeTransferHandlerHelper helper) implements IUniversalRecipeTransferHandler<PatEditorMenu> {
        @Override public Class<PatEditorMenu> getContainerClass() { return PatEditorMenu.class; }
        @Override public Optional<MenuType<PatEditorMenu>> getMenuType() { return Optional.of(PatMenus.EDITOR.get()); }

        @Override public IRecipeTransferError transferRecipe(PatEditorMenu menu,Object recipe,IRecipeSlotsView slots,
                                                            Player player,boolean maximum,boolean commit) {
            var categories=PackagedAutoJEIPlugin.getRecipeCategoriesForRecipe(recipe);
            var type=PackagedAutoApi.instance().getRecipeTypeRegistry().values().stream()
                    .filter(EditorInventory::allowed)
                    .filter(t -> t.getJEICategories().stream().anyMatch(categories::contains))
                    .min(Comparator.comparingInt(t -> t.getJEICategories().size())).orElse(null);
            if (type==null) return error("jei_no_type");
            var ingredients=type.getRecipeTransferMap(new RecipeSlotsViewWrapper(recipe,slots));
            if (ingredients==null || ingredients.isEmpty()) return error("jei_no_transfer");
            var fill=new EditorFill(menu.containerId,type.getName(),ingredients);
            if (!EditorInventory.accepts(type,ingredients) || !fill.fits(player.registryAccess())) return error("jei_no_transfer");
            if (commit) PatNetwork.fill(fill);
            return null;
        }

        private IRecipeTransferError error(String key) {
            return helper.createUserErrorWithTooltip(Component.translatable("gui.packagedautoterminals."+key));
        }
    }

    @Override public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(PatEditorScreen.class,new mezz.jei.api.gui.handlers.IGuiContainerHandler<PatEditorScreen>() {
            @Override public List<Rect2i> getGuiExtraAreas(PatEditorScreen screen) { return screen.extraAreas(); }
        });
        registration.addGhostIngredientHandler(PatEditorScreen.class,new Ghosts());
    }

    private static final class Ghosts implements IGhostIngredientHandler<PatEditorScreen> {
        @Override public <I> List<Target<I>> getTargetsTyped(PatEditorScreen screen,ITypedIngredient<I> ingredient,boolean start) {
            var object=ingredient.getIngredient();
            var stack=object instanceof ItemStack item ? item.copy() : PackagedAutoApi.instance().miscHelper().tryMakeVolumePackage(object);
            var type=screen.currentType();
            if (stack.isEmpty() || !EditorInventory.allowed(type)) return List.of();
            var targets=new java.util.ArrayList<Target<I>>();
            var menu=screen.getMenu();
            for (int i=0;i<EditorInventory.PREVIEW;i++) {
                if (!EditorInventory.editable(type,i)) continue;
                var slot=(appeng.menu.slot.FakeSlot)menu.getSlot(i);
                var area=new Rect2i(screen.getGuiLeft()+slot.x,screen.getGuiTop()+slot.y,16,16);
                targets.add(new Target<>() {
                    @Override public Rect2i getArea() { return area; }
                    @Override public void accept(I value) { slot.setFilterTo(stack); }
                });
            }
            return targets;
        }
        @Override public void onComplete() {}
    }
}
