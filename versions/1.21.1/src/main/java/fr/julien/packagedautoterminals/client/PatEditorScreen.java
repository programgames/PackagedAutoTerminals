package fr.julien.packagedautoterminals.client;

import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.style.ScreenStyle;
import fr.julien.packagedautoterminals.common.EditorInventory;
import fr.julien.packagedautoterminals.menu.PatEditorMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.lwjgl.glfw.GLFW;
import thelm.packagedauto.api.IPackageRecipeType;
import thelm.packagedauto.api.PackagedAutoApi;

public final class PatEditorScreen extends AEBaseScreen<PatEditorMenu> {
    private EditBox name, factor;
    private AmountPanel panel;
    private String previousName;
    private boolean scaling;
    private Button multiply, divide;
    private Button save;
    private int amountSlot = -1;
    private boolean keepRatio;
    private long confirmLeave, confirmDelete;
    private int page;

    public PatEditorScreen(PatEditorMenu menu, Inventory inventory, Component title, ScreenStyle style) {
        super(menu,inventory,title,style);
    }

    private static Component label(String key) {
        return Component.translatable("gui.packagedautoterminals."+key);
    }

    private Button button(int x,int y,int width,Component text,Runnable action) {
        return addRenderableWidget(Button.builder(text,b -> action.run())
                .bounds(leftPos+x,topPos+y,width,16).build());
    }

    @Override protected void init() {
        super.init();
        save = button(8,235,52,label("save"),() -> menu.action("save"));
        button(61,235,52,label("delete"),() -> {
            long now=net.minecraft.Util.getMillis();
            if (now<confirmDelete) { menu.action("delete"); confirmDelete=0; }
            else confirmDelete=now+3000;
        });
        button(114,235,52,label("clear"),() -> menu.action("clear"));
        button(195,235,55,label("back"),this::back);
        button(190,92,29,Component.literal("<"),() -> menu.changeType(true));
        button(220,92,29,Component.literal(">"),() -> menu.changeType(false));
        closeAmount();
        if (!menu.holderMode) {
            name=addRenderableWidget(new EditBox(font,leftPos+8,topPos+5,158,13,label("name_hint")));
            name.setMaxLength(32);
            name.setHint(label("name_hint"));
        } else button(114,3,54,label("holder_sync"),() -> menu.action("sync"));
        factor=addRenderableWidget(new EditBox(font,leftPos+172,topPos+24,32,14,label("scale_title")));
        factor.setValue("2");
        factor.setFilter(v -> v.length()<=2 && v.chars().allMatch(Character::isDigit));
        multiply=button(206,24,20,Component.literal("\u00d7"),() -> applyFactor(1));
        divide=button(228,24,20,Component.literal("\u00f7"),() -> applyFactor(-1));
        button(216,4,34,Component.literal("\u00d7N"),() -> showScale(!scaling));
        showScale(false);
    }

    private void showScale(boolean show) {
        scaling=show;
        factor.visible=show;
        multiply.visible=show;
        divide.visible=show;
        if (show) setFocused(factor);
    }

    private void applyFactor(int sign) {
        if (!factor.getValue().isEmpty()) menu.requestScale(sign*Integer.parseInt(factor.getValue()));
        showScale(false);
    }

    @Override public void containerTick() {
        super.containerTick();
        save.active=menu.valid;
        if (name!=null && !menu.groupName.equals(previousName)) {
            previousName=menu.groupName;
            name.setValue(previousName);
        }
    }

    private void closeAmount() {
        amountSlot=-1;
        if (panel!=null) keepRatio=panel.ratio;
        panel=null;
        setFocused(null);
    }

    public java.util.List<net.minecraft.client.renderer.Rect2i> extraAreas() {
        return panel==null?java.util.List.of():java.util.List.of(panel.bounds);
    }

    @Override public void render(GuiGraphics g,int mx,int my,float partial) {
        super.render(g,mx,my,partial);
        if (panel!=null) panel.render(g,mx,my,partial);
    }

    @Override public boolean charTyped(char character,int mods) {
        return panel!=null ? panel.input.charTyped(character,mods) : super.charTyped(character,mods);
    }

    private void back() {
        if (menu.dirty && confirmLeave<net.minecraft.Util.getMillis()) {
            confirmLeave=net.minecraft.Util.getMillis()+3000;
            return;
        }
        menu.action("back");
    }

    public IPackageRecipeType currentType() { return PackagedAutoApi.instance().getRecipeType(menu.typeId); }

    private int slotAmount(int index) {
        var stack=menu.editor.getStackInSlot(index);
        return stack.has(thelm.packagedauto.component.PackagedAutoDataComponents.VOLUME_PACKAGE_STACK)
                ? EditorInventory.amount(stack) : menu.counts[index];
    }

    @Override public void drawFG(GuiGraphics g,int ox,int oy,int mx,int my) {
        if (menu.holderMode && menu.drift) g.drawString(font,label("holder_drift"),8,21,0x982D21,false);
        var type=currentType();
        if (type!=null) {
            g.drawString(font,font.plainSubstrByWidth(type.getShortDisplayName().getString(),65),188,76,0x303038,false);
            var machine=fr.julien.packagedautoterminals.common.CrafterTypes.iconFor(type);
            if (!machine.isEmpty()) {
                g.renderItem(machine,171,94);
                if (mx-ox>=171 && mx-ox<187 && my-oy>=94 && my-oy<110) g.renderTooltip(font,machine,mx-ox,my-oy);
            }
            for (int i=0;i<90;i++) {
                var slot=menu.getSlot(i);
                if (!type.getEnabledSlots().contains(i) && slot.getItem().isEmpty()) {
                    g.fill(slot.x,slot.y,slot.x+16,slot.y+16,0x60404048);
                }
                int count=slotAmount(i);
                if (slot.getItem().has(thelm.packagedauto.component.PackagedAutoDataComponents.VOLUME_PACKAGE_STACK)) {
                    var buckets=java.math.BigDecimal.valueOf(count,3).stripTrailingZeros();
                    String text=buckets.compareTo(java.math.BigDecimal.valueOf(1000))>=0
                            ? buckets.movePointLeft(3).stripTrailingZeros().toPlainString()+"K" : buckets.toPlainString();
                    g.pose().pushPose();
                    g.pose().translate(slot.x+16,slot.y+16,200);
                    float scale=Math.min(0.75f,16.0f/Math.max(1,font.width(text)));
                    g.pose().scale(scale,scale,1);
                    g.drawString(font,text,-font.width(text),-8,0xffffff,true);
                    g.pose().popPose();
                } else if (count>1) g.renderItemDecorations(font,slot.getItem(),slot.x,slot.y,String.valueOf(count));
            }
        }
        int limit=tabCount();
        for (int i=0;i<Math.min(20,limit-page);i++) {
            int tab=i+page, x=8+i%10*18, y=32+i/10*18;
            if (tab == (menu.selected < 0 ? menu.recipeCount : menu.selected)) g.renderOutline(x-1,y-1,18,18,0xff388c46);
            if (menu.dirty && tab==(menu.selected<0?menu.recipeCount:menu.selected)) g.fill(x+12,y,x+16,y+4,0xffcb3437);
            if (tab<menu.recipeCount) {
                var icon=menu.tabIcons.getStackInSlot(tab);
                if (!icon.isEmpty()) g.renderItem(icon,x,y);
            }
        }
        if (limit>20) g.drawString(font,page==0?">":"<",194,47,0x303038,false);
        if (amountSlot<0) {
            Component status = menu.message;
            if (confirmDelete>net.minecraft.Util.getMillis()) status=label("delete_confirm");
            if (confirmLeave>net.minecraft.Util.getMillis()) status=label("unsaved");
            g.drawString(font,font.plainSubstrByWidth(status.getString(),245),7,21,menu.refused?0x982D21:0x305936,false);
        }
    }

    private int tabCount() {
        return menu.recipeCount+(menu.recipeCount<fr.julien.packagedautoterminals.common.RecipeWriter.maxRecipes()?1:0);
    }

    @Override public boolean mouseClicked(double mx,double my,int button) {
        int x=(int)mx-leftPos, y=(int)my-topPos;
        if (panel!=null) { panel.click(mx,my,button); return true; }
        if (button==0 && y>=32 && y<68) {
            if (x>=188 && x<211 && tabCount()>20) { page=page==0?1:0; return true; }
            if (x>=8 && x<188) {
                int tab=page+(y-32)/18*10+(x-8)/18;
                if (tab<tabCount()) menu.changeTab(tab==menu.recipeCount?-1:tab);
                return true;
            }
        }
        var slot=getSlotUnderMouse();
        if (button == 1 && slot != null && slot.hasItem() && EditorInventory.editable(currentType(), slot.index)) {
            menu.changeAmount(slot.index, 0, false);
            return true;
        }
        if (slot!=null && slot.index<90 && slot.hasItem() && (button==2 || button==0 && menu.getCarried().isEmpty())) {
            if (!EditorInventory.editable(currentType(),slot.index)) return true;
            amountSlot=slot.index;
            int px=Math.max(0,Math.min(width-128,(int)mx+8));
            int py=Math.max(0,Math.min(height-107,(int)my-107));
            var stack=slot.getItem();
            panel=new AmountPanel(font,px,py,stack.getHoverName().getString(),slotAmount(slot.index),
                    stack.has(thelm.packagedauto.component.PackagedAutoDataComponents.VOLUME_PACKAGE_STACK),keepRatio,count -> {
                        menu.changeAmount(amountSlot,count,panel.ratio);
                        closeAmount();
                    },this::closeAmount);
            return true;
        }
        return super.mouseClicked(mx,my,button);
    }

    @Override public boolean mouseScrolled(double x,double y,double horizontal,double delta) {
        if (panel!=null) return true;
        var slot=getSlotUnderMouse();
        if (slot!=null && slot.index<90 && slot.hasItem() && delta!=0) {
            boolean fluid=slot.getItem().has(thelm.packagedauto.component.PackagedAutoDataComponents.VOLUME_PACKAGE_STACK);
            int step=fluid ? (hasControlDown()?10000:hasShiftDown()?1000:100) : (hasControlDown()?64:hasShiftDown()?10:1);
            menu.changeAmount(slot.index,Math.max(1,slotAmount(slot.index)+(delta>0?step:-step)),false);
            return true;
        }
        return super.mouseScrolled(x,y,horizontal,delta);
    }

    @Override public boolean keyPressed(int key,int scan,int mods) {
        if (panel!=null) { panel.key(key,scan,mods); return true; }
        if (key==GLFW.GLFW_KEY_ESCAPE) {
            if (scaling) showScale(false);
            else if (name!=null && name.isFocused()) back();
            else back();
            return true;
        }
        if (key==GLFW.GLFW_KEY_ENTER || key==GLFW.GLFW_KEY_KP_ENTER) {
            if (name!=null && name.isFocused()) {
                menu.requestRename(name.getValue());
                setFocused(null);
            } else if (scaling) applyFactor(1);
            else if (save.active) menu.action("save");
            return true;
        }
        return super.keyPressed(key,scan,mods);
    }
}
