package fr.julien.packagedautoterminals.common;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;
import org.junit.Test;

/**
 * The names the player gives to machine groups.
 *
 * <p>Two defects fixed here are checked below: a name was stored by position alone, so two
 * machines at the same coordinates in two dimensions shared it, and a name read from the wire
 * carried whatever the sender wrote.
 */
public class GroupNamesTest {

    private static final BlockPos POS = new BlockPos(100, 64, 100);

    @Test
    public void aNameIsReadBackWhereItWasWritten() {
        GroupNames names = new GroupNames();
        names.set("minecraft:overworld", POS, "ingots");
        assertEquals("ingots", names.get("minecraft:overworld", POS));
    }

    @Test
    public void twoDimensionsNoLongerShareOneEntry() {
        GroupNames names = new GroupNames();
        names.set("minecraft:overworld", POS, "overworld");
        names.set("minecraft:the_nether", POS, "nether");

        assertEquals("overworld", names.get("minecraft:overworld", POS));
        assertEquals("nether", names.get("minecraft:the_nether", POS));
    }

    @Test
    public void anUnknownMachineHasNoName() {
        assertEquals("", new GroupNames().get("minecraft:overworld", POS));
    }

    @Test
    public void anEmptyNameRemovesTheEntry() {
        GroupNames names = new GroupNames();
        names.set("minecraft:overworld", POS, "ingots");
        names.set("minecraft:overworld", POS, "   ");
        assertEquals("", names.get("minecraft:overworld", POS));
    }

    @Test
    public void aBrokenMachineLosesItsNameAndOnlyItsName() {
        GroupNames names = new GroupNames();
        names.set("minecraft:overworld", POS, "ingots");
        names.set("minecraft:the_nether", POS, "nether");
        names.setDirty(false);

        names.remove("minecraft:overworld", POS);

        assertEquals("", names.get("minecraft:overworld", POS));
        assertEquals("nether", names.get("minecraft:the_nether", POS));
        assertTrue(names.isDirty());
    }

    @Test
    public void breakingAnUnnamedBlockLeavesTheSaveUntouched() {
        GroupNames names = new GroupNames();
        names.remove("minecraft:overworld", POS);
        assertFalse(names.isDirty());
    }

    @Test
    public void theSectionSignIsDropped() {
        // It opens a colour code in every Minecraft screen, and would paint the rest of the
        // row, or hide the state of the group.
        assertEquals("red", GroupNames.sanitize("§cred"));
    }

    @Test
    public void controlCharactersAreDropped() {
        // The feedback separator is one of them.
        assertEquals("ab", GroupNames.sanitize("a\u0001b"));
    }

    @Test
    public void aLongNameIsCutToThirtyTwoCharacters() {
        StringBuilder tooLong = new StringBuilder();
        for (int i = 0; i < 100; i++) {
            tooLong.append('x');
        }
        assertEquals(GroupNames.MAX_LENGTH, GroupNames.sanitize(tooLong.toString()).length());
    }

    @Test
    public void aNameOfAnotherAlphabetIsCutByCharacterAndNotByByte() {
        StringBuilder japanese = new StringBuilder();
        for (int i = 0; i < 50; i++) {
            japanese.append('包');
        }
        String clean = GroupNames.sanitize(japanese.toString());
        assertEquals(GroupNames.MAX_LENGTH, clean.length());
        assertTrue(clean.indexOf('�') < 0);
    }

    @Test
    public void nullIsAnEmptyName() {
        assertEquals("", GroupNames.sanitize(null));
    }

    @Test
    public void theNamesSurviveASaveAndAReload() {
        GroupNames saved = new GroupNames();
        saved.set("minecraft:overworld", POS, "overworld");
        saved.set("minecraft:the_nether", POS, "nether");

        GroupNames loaded = GroupNames.load(saved.save(new CompoundTag(), null));

        assertEquals("overworld", loaded.get("minecraft:overworld", POS));
        assertEquals("nether", loaded.get("minecraft:the_nether", POS));
    }

    @Test
    public void anEntryWrittenBeforeTheFixIsReadAsTheOverworld() {
        // The old format carried the position alone. A single player world keeps its
        // machines in dimension zero, which is what a missing field reads as.
        CompoundTag old = new CompoundTag();
        net.minecraft.nbt.ListTag entries = new net.minecraft.nbt.ListTag();
        CompoundTag entry = new CompoundTag();
        entry.putLong("Pos", POS.asLong());
        entry.putString("Name", "ingots");
        entries.add(entry);
        old.put("Entries", entries);

        GroupNames loaded = GroupNames.load(old);

        assertEquals("ingots", loaded.get("minecraft:overworld", POS));
    }
}
