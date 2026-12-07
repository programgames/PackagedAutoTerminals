package fr.julien.packagedautoterminals.gametest;

import fr.julien.packagedautoterminals.Reference;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Reference.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PortSmokeTest {
    @GameTest(template = "empty")
    public static void serverStarts(GameTestHelper helper) {
        helper.succeed();
    }
}
