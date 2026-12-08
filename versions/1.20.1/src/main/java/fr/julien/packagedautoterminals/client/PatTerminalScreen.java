package fr.julien.packagedautoterminals.client;

import java.util.*;
import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.style.ScreenStyle;
import appeng.client.gui.widgets.Scrollbar;
import appeng.init.client.InitScreens;
import fr.julien.packagedautoterminals.Reference;
import fr.julien.packagedautoterminals.common.SearchQuery;
import fr.julien.packagedautoterminals.menu.PatTerminalMenu;
import fr.julien.packagedautoterminals.registry.PatMenus;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import static fr.julien.packagedautoterminals.client.TerminalListing.label;

@Mod.EventBusSubscriber(modid = Reference.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PatTerminalScreen extends AEBaseScreen<PatTerminalMenu> {
    private static final ResourceLocation SHEET = new ResourceLocation(Reference.MOD_ID,"textures/guis/pat_terminal.png");
    private static final int LIST_TOP = 47, ROW = 18, FOOTER = 104;
    private static final int INK = 0x303038, WARNING = 0x982D21;
    private static final String[] SORT = {"sort_name","sort_machine","sort_recipes"};
    private final Scrollbar scroll = widgets.addScrollBar("scrollbar");
    private final Set<String> expanded = new HashSet<>();
    private int visible, sort, matches;
    private boolean machines, problems, dirty = true;
    private long revision = -1;
    private EditBox search;
    private TerminalListing listing;
    private List<TerminalListing.Row> rows = List.of();

    public PatTerminalScreen(PatTerminalMenu menu, Inventory inventory, Component title, ScreenStyle style) {
        super(menu, inventory, title, style);
    }

    @SubscribeEvent
    public static void register(FMLClientSetupEvent event) {
        event.enqueueWork(() -> InitScreens.register(PatMenus.EDITOR.get(), PatEditorScreen::new,
                "/screens/packagedautoterminals/editor.json"));
        event.enqueueWork(() -> InitScreens.register(PatMenus.TERMINAL.get(), PatTerminalScreen::new,
                "/screens/packagedautoterminals/terminal.json"));
    }

    @Override
    protected void init() {
        visible = Math.max(1, Math.min(16,(height - LIST_TOP - FOOTER - 24) / ROW));
        imageHeight = LIST_TOP + visible * ROW + FOOTER;
        imageWidth = 320;
        super.init();
        scroll.setHeight(visible * ROW);
        String previous = search == null ? "" : search.getValue();
        search = new EditBox(font,leftPos + 164,topPos + 7,118,10,Component.literal(label("search_hint")));
        search.setBordered(false);
        search.setMaxLength(64);
        search.setValue(previous);
        search.setResponder(value -> resetList());
        addRenderableWidget(search);
        setInitialFocus(search);
        dirty = true;
    }

    private void resetList() {
        scroll.setRange(0,0,1);
        dirty = true;
    }

    private void updateRows() {
        if (revision != menu.revision()) {
            revision = menu.revision();
            listing = new TerminalListing(menu.rows());
            dirty = true;
        }
        if (machines && !menu.machinesTab) {
            machines = false;
            resetList();
        }
        if (!dirty) return;
        var query = SearchQuery.parse(search.getValue());
        rows = machines ? listing.machineRows(query,problems,sort) : listing.patterns(query,expanded,problems,sort);
        matches=(int)rows.stream().filter(r -> machines ? !r.positions().isEmpty() :
                listing.targets.containsKey(r) && listing.targets.get(r).recipe()>=0).count();
        scroll.setRange(0,Math.max(0,rows.size()-visible),2);
        dirty = false;
    }

    private static void sprite(GuiGraphics g,int x,int y,int u,int v,int w,int h) {
        g.blit(SHEET,x,y,u,v,w,h,512,512);
    }

    @Override
    public void drawBG(GuiGraphics g,int x,int y,int mx,int my,float partial) {
        int bottom = LIST_TOP + visible * ROW;
        sprite(g,x,y,0,0,320,bottom);
        sprite(g,x,y+bottom,0,LIST_TOP+16*ROW,320,FOOTER);
    }

    @Override
    public void drawFG(GuiGraphics g,int ox,int oy,int mx,int my) {
        updateRows();
        int x = mx-ox, y = my-oy;
        sprite(g,153,7,330,90,8,8);
        if (!search.getValue().isEmpty()) sprite(g,284,6,370,90,10,10);
        tab(g,8,"tab_patterns",!machines);
        if (menu.machinesTab) tab(g,104,"tab_machines",machines);
        sprite(g,234,27,356,90,10,10);
        sprite(g,261,27,384,90,12,12);
        if (problems) g.fill(281,24,299,42,0xffdbac76);
        sprite(g,284,27,400,90,12,12);
        int start = scroll.getCurrentScroll();
        String tooltip = "";
        for (int i=0;i<visible && start+i<rows.size();i++) {
            var row = rows.get(start+i);
            int top = LIST_TOP + ROW*i;
            boolean hovered = x>=8 && x<296 && y>=top && y<top+ROW;
            if (((start+i)&1)!=0) g.fill(9,top+1,295,top+ROW-1,0x10202028);
            if (hovered) g.fill(9,top+1,295,top+ROW-1,0x307db4c4);
            boolean group = row.group()!=null;
            if (group) {
                boolean open = expanded.contains(TerminalListing.key(row.group())) || !SearchQuery.parse(search.getValue()).isEmpty();
                sprite(g,11,top+5,open?340:330,20,8,8);
            }
            if (!row.icon().isEmpty()) g.renderItem(row.icon(),22,top+1);
            if (!row.positions().isEmpty()) sprite(g,281,top+3,330,4,12,12);
            int color = row.warning()?WARNING:INK;
            int right = 277;
            var badge=listing.badges.get(row.group());
            if (badge!=null) {
                g.renderItem(badge.icon(),260,top+1);
                if (!badge.present()) g.fill(260,top+1,276,top+17,0x80502020);
                right-=20;
            }
            if (!row.status().isEmpty()) {
                String status = font.plainSubstrByWidth(row.status(),105);
                int w = font.width(status);
                g.fill(right-w-4,top+3,right,top+15,row.warning()?0xffeed0c3:0xffd5ddda);
                g.drawString(font,status,right-w-2,top+5,color,false);
                right -= w+8;
            }
            g.drawString(font,font.plainSubstrByWidth(row.name(),right-41),41,top+5,color,false);
            if (hovered) tooltip = x>=279 && !row.positions().isEmpty()?label("locate_hint"):row.name() + (row.hint().isEmpty()?"":"\n"+row.hint());
        }
        if (rows.isEmpty()) {
            String message = label(search.getValue().isEmpty() && !problems ? "empty":"no_result");
            g.drawString(font,font.plainSubstrByWidth(message,278),14,LIST_TOP+5,INK,false);
        }
        int count = listing.providerCount;
        String summary = label(count==1?"summary_machine":"summary_machines",count) + " · " + TerminalListing.quantity(listing.recipeCount);
        String statusText=menu.feedback.getString();
        g.drawString(font,font.plainSubstrByWidth(statusText.isEmpty()?summary:statusText,298),12,LIST_TOP+ROW*visible+6,
                !statusText.isEmpty() && menu.refused?WARNING:INK,false);
        if (!search.getValue().isBlank() && statusText.isEmpty()) {
            String found=label(matches==1?"result":"results",matches);
            g.drawString(font,found,308-font.width(found),LIST_TOP+ROW*visible+6,INK,false);
        }
        if (y>=22 && y<44 && x>=230 && x<250) tooltip=label("open_holders");
        if (y>=22 && y<44 && x>=256 && x<278) tooltip=label(SORT[sort]);
        if (y>=22 && y<44 && x>=279 && x<301) tooltip=label("filter_problems");
        if (y>=4 && y<18 && x>=150 && x<296) tooltip=label("search_hint_mod")+"\n"+label("search_hint_type");
        if (!tooltip.isEmpty()) {
            List<net.minecraft.util.FormattedCharSequence> lines = new ArrayList<>();
            for (String line : tooltip.split("\n")) lines.addAll(font.split(Component.literal(line),Math.min(240,width-16)));
            g.renderTooltip(font,lines,x,y);
        }
    }

    private void tab(GuiGraphics g,int left,String name,boolean active) {
        sprite(g,left,22,330,active?64:40,92,22);
        String text = font.plainSubstrByWidth(label(name),86);
        g.drawString(font,text,left+(92-font.width(text))/2,29,INK,false);
    }

    @Override
    public boolean mouseClicked(double mouseX,double mouseY,int button) {
        int x = (int)mouseX-leftPos, y = (int)mouseY-topPos;
        if ((button == 0 || button == 1) && x >= 21 && x < 279 && y >= LIST_TOP && y < LIST_TOP + visible * ROW) {
            updateRows();
            int index = scroll.getCurrentScroll() + (y-LIST_TOP)/ROW;
            if (index < rows.size()) {
                var target = listing.targets.get(rows.get(index));
                if (!machines && target != null) {
                    if (hasShiftDown() && button==0 && (rows.get(index).group()!=null)) {
                        menu.rowAction(target.provider(),-1,PatTerminalMenu.Operation.RETURN);
                    } else if (hasShiftDown() && button==1 && target.recipe()>=0) {
                        menu.rowAction(target.provider(),target.recipe(),PatTerminalMenu.Operation.DELETE);
                    } else if (button==0 && x>=200 && (rows.get(index).group()!=null)
                            && rows.get(index).group().fix()!=fr.julien.packagedautoterminals.common.ProviderPairing.Fix.NONE) {
                        menu.rowAction(target.provider(),-1,PatTerminalMenu.Operation.REPAIR);
                    } else menu.edit(target.provider(),button == 0 ? -1 : target.recipe());
                    return true;
                }
            }
        }
        if (button == 0) {
            if (x>=282 && x<297 && y>=4 && y<18) {
                search.setValue("");
                setFocused(search);
                return true;
            }
            if (y>=22 && y<44) {
                if (x>=8 && x<100) machines=false;
                else if (x>=104 && x<196 && menu.machinesTab) machines=true;
                else if (x>=230 && x<250) { menu.openHolders(); return true; }
                else if (x>=256 && x<278) sort=(sort+1)%SORT.length;
                else if (x>=279 && x<301) problems=!problems;
                else return super.mouseClicked(mouseX,mouseY,button);
                resetList();
                return true;
            }
            if (x>=8 && x<296 && y>=LIST_TOP && y<LIST_TOP+visible*ROW) {
                updateRows();
                int index = scroll.getCurrentScroll()+(y-LIST_TOP)/ROW;
                if (index >= rows.size()) return true;
                var row = rows.get(index);
                if (x>=279 && !row.positions().isEmpty()) {
                    if (minecraft.level.dimension().location().toString().equals(row.dimension())) {
                        BlockHighlighter.highlight(minecraft.level,row.positions());
                        onClose();
                    } else minecraft.player.displayClientMessage(Component.literal(label("other_dimension")),true);
                } else if (row.group()!=null) {
                    String key=TerminalListing.key(row.group());
                    if (!expanded.remove(key)) expanded.add(key);
                    dirty=true;
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX,mouseY,button);
    }

    @Override
    public boolean keyPressed(int key,int scan,int modifiers) {
        if (search.isFocused() && minecraft.options.keyInventory.matches(key,scan)) {
            // Let charTyped insert a printable inventory binding into the query.
            return true;
        }
        return super.keyPressed(key,scan,modifiers);
    }
}
