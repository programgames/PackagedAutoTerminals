package fr.julien.packagedautoterminals.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Modal quantity editor. Its bounds are also the JEI exclusion area. */
final class AmountPanel {
    private static final int WIDTH=128, HEIGHT=107;
    final Rect2i bounds;
    final EditBox input;
    boolean ratio;
    private final String item;
    private final int[] steps;
    private final int limit;
    private final Font font;
    private final IntConsumer apply;
    private final Runnable cancel;
    private final List<Button> buttons=new ArrayList<>();

    AmountPanel(Font font,int x,int y,String item,int count,boolean fluid,boolean ratio,IntConsumer apply,Runnable cancel) {
        this.font=font;
        this.item=item;
        this.apply=apply;
        this.cancel=cancel;
        this.ratio=ratio;
        limit=fluid?1_000_000_000:4096;
        steps=fluid?new int[]{10,100,1000}:new int[]{1,10,64};
        bounds=new Rect2i(x,y,WIDTH,HEIGHT);
        input=new EditBox(font,x+5,y+32,118,14,Component.translatable("gui.packagedautoterminals.set"));
        input.setMaxLength(10);
        input.setFilter(value -> value.chars().allMatch(Character::isDigit));
        input.setValue(String.valueOf(count));
        input.setFocused(true);
        input.setHighlightPos(0);
        for (int i=0;i<6;i++) {
            int index=i;
            add(x+4+i%3*40,y+(i<3?15:48),39,Component.empty(),() -> step(index));
        }
        add(x+4,y+66,120,Component.empty(),() -> this.ratio=!this.ratio);
        add(x+4,y+86,59,label("set"),this::submit);
        add(x+65,y+86,59,label("cancel"),cancel);
    }

    private static Component label(String key) { return Component.translatable("gui.packagedautoterminals."+key); }

    private void add(int x,int y,int width,Component title,Runnable run) {
        buttons.add(Button.builder(title,b -> run.run()).bounds(x,y,width,15).build());
    }

    private int unit(int index) {
        return Screen.hasShiftDown() ? switch(index%3) { case 0 -> 2; case 1 -> 3; default -> 5; } : steps[index%3];
    }

    private long value() {
        return input.getValue().isEmpty()?0:Long.parseLong(input.getValue());
    }

    private void step(int index) {
        long value=value();
        int n=unit(index);
        if (Screen.hasShiftDown()) value=index<3?value*n:value/n;
        else value+=index<3?n:-n;
        input.setValue(String.valueOf(Math.max(0,Math.min(limit,value))));
    }

    private void submit() {
        long count=value();
        if (count<=limit) apply.accept((int)count);
    }

    void render(GuiGraphics g,int mx,int my,float partial) {
        int x=bounds.getX(), y=bounds.getY();
        g.pose().pushPose();
        g.pose().translate(0,0,500);
        g.fill(x,y,x+WIDTH,y+HEIGHT,0xffc6c6c6);
        g.renderOutline(x,y,WIDTH,HEIGHT,0xff484848);
        g.drawString(font,font.plainSubstrByWidth(item,118),x+5,y+4,0x303038,false);
        for (int i=0;i<6;i++) {
            String prefix=Screen.hasShiftDown()?(i<3?"x":"/"):(i<3?"+":"-");
            buttons.get(i).setMessage(Component.literal(prefix+unit(i)));
        }
        buttons.get(6).setMessage(Component.literal(ratio?"[x] ":"[ ] ").append(label("keep_ratio")));
        for (var button:buttons) button.render(g,mx,my,partial);
        input.render(g,mx,my,partial);
        g.pose().popPose();
    }

    void click(double mx,double my,int button) {
        if (!bounds.contains((int)mx,(int)my)) { cancel.run(); return; }
        for (var widget:buttons) if (widget.mouseClicked(mx,my,button)) return;
        input.mouseClicked(mx,my,button);
        input.setFocused(true);
    }

    void key(int key,int scan,int mods) {
        if (key==GLFW.GLFW_KEY_ESCAPE) cancel.run();
        else if (key==GLFW.GLFW_KEY_ENTER || key==GLFW.GLFW_KEY_KP_ENTER) submit();
        else input.keyPressed(key,scan,mods);
    }
}
