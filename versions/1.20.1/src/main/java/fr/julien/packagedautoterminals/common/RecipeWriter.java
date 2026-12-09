package fr.julien.packagedautoterminals.common;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.api.IPackageRecipeList;
import thelm.packagedauto.api.IPackageRecipeListItem;
import thelm.packagedauto.block.entity.EncoderBlockEntity;

public final class RecipeWriter {
    private RecipeWriter() {}

    public enum Outcome { CHANGED, UNCHANGED, FULL }

    public static int maxRecipes() {
        return EncoderBlockEntity.patternSlots;
    }

    public static Outcome editHolder(ItemStack holder, IPackageRecipeInfo oldRecipe,
                                     IPackageRecipeInfo newRecipe) {
        if (!(holder.getItem() instanceof IPackageRecipeListItem)) {
            return Outcome.UNCHANGED;
        }
        List<IPackageRecipeInfo> recipes = new ArrayList<>(recipesOf(holder));
        Outcome outcome = edit(recipes, oldRecipe, newRecipe, maxRecipes());
        if (outcome != Outcome.CHANGED) {
            return outcome;
        }
        return setRecipes(holder, recipes) ? Outcome.CHANGED : Outcome.UNCHANGED;
    }

    /**
     * The list part of {@link #editHolder}: applies the change to {@code recipes}, in place.
     *
     * @return {@link Outcome#CHANGED} when the list now carries the change. The list is left
     *         untouched otherwise.
     */
    public static Outcome edit(List<IPackageRecipeInfo> recipes, IPackageRecipeInfo oldRecipe,
                               IPackageRecipeInfo newRecipe, int max) {
        int index = indexOf(recipes, oldRecipe);

        if (newRecipe == null) {
            if (index < 0) {
                return Outcome.UNCHANGED;
            }
            // Every copy goes, not the first one.
            //
            // A recipe holder can list the same recipe twice, and the terminal shows the
            // distinct ones. Removing one copy left the row on screen, so the player clicked
            // delete again, and again, with nothing telling them why.
            while (index >= 0) {
                recipes.remove(index);
                index = indexOf(recipes, oldRecipe);
            }
        } else if (index >= 0) {
            recipes.set(index, newRecipe);
        } else {
            // The machine does not carry this recipe yet: it receives it.
            if (indexOf(recipes, newRecipe) >= 0) {
                return Outcome.UNCHANGED;
            }
            // Last guard. The editor refuses a full group before it reaches this point, so
            // nothing is ever written by halves.
            if (recipes.size() >= max) {
                return Outcome.FULL;
            }
            recipes.add(newRecipe);
        }
        return Outcome.CHANGED;
    }

    /**
     * Replaces every recipe of {@code from} by the recipe at the same position in {@code to},
     * in one write per holder, keeping the order (D44).
     *
     * <p>One recipe at a time through {@link #apply} would pass through states where a scaled
     * recipe equals one not yet scaled, and the holder would briefly list it twice.
     */
    public static boolean mapHolder(ItemStack holder, List<IPackageRecipeInfo> from,
                                    List<IPackageRecipeInfo> to) {
        List<IPackageRecipeInfo> recipes = new ArrayList<>(recipesOf(holder));
        return map(recipes, from, to) && setRecipes(holder, recipes);
    }

    /** The list part of {@link #mapHolder}, in place. True when one recipe changed. */
    public static boolean map(List<IPackageRecipeInfo> recipes, List<IPackageRecipeInfo> from,
                              List<IPackageRecipeInfo> to) {
        boolean changed = false;
        for (int i = 0; i < recipes.size(); i++) {
            int match = indexOf(from, recipes.get(i));
            if (match >= 0) {
                recipes.set(i, to.get(match));
                changed = true;
            }
        }
        return changed;
    }

    /**
     * Appends to {@code recipes} every recipe of {@code wanted} it lacks, in order. Deletes
     * nothing, so a blank list becomes a copy of {@code wanted}.
     *
     * @return how many recipes were appended
     */
    public static int addMissing(List<IPackageRecipeInfo> recipes, List<IPackageRecipeInfo> wanted) {
        int before = recipes.size();
        for (IPackageRecipeInfo recipe : wanted) {
            if (indexOf(recipes, recipe) < 0) {
                recipes.add(recipe);
            }
        }
        return recipes.size() - before;
    }

    /** Recipes listed by a holder. Empty for anything that is not a recipe holder. */
    public static List<IPackageRecipeInfo> recipesOf(ItemStack holder) {
        if (!(holder.getItem() instanceof IPackageRecipeListItem)) {
            return new ArrayList<>();
        }
        IPackageRecipeList recipeList = ((IPackageRecipeListItem) holder.getItem()).getRecipeList(holder);
        return recipeList == null ? new ArrayList<>() : recipeList.getRecipeList();
    }

    /** Replaces the list of a holder, in place. False when the item refuses. */
    public static boolean setRecipes(ItemStack holder, List<IPackageRecipeInfo> recipes) {
        if (!(holder.getItem() instanceof IPackageRecipeListItem)) {
            return false;
        }
        IPackageRecipeListItem holderItem = (IPackageRecipeListItem) holder.getItem();
        IPackageRecipeList recipeList = holderItem.getRecipeList(holder);
        if (recipeList == null) {
            return false;
        }
        recipeList.setRecipeList(recipes);
        holderItem.setRecipeList(holder, recipeList);
        return true;
    }

    /**
     * Where {@code recipe} sits in {@code recipes} now: at {@code index} when it is still there,
     * elsewhere when the list moved, -1 when it is gone.
     *
     * <p>The terminal computes {@code index} on a snapshot that can be a second old.
     */
    public static int resolve(List<IPackageRecipeInfo> recipes, int index, IPackageRecipeInfo recipe) {
        if (index >= 0 && index < recipes.size() && recipes.get(index).equals(recipe)) {
            return index;
        }
        return indexOf(recipes, recipe);
    }

    private static int indexOf(List<IPackageRecipeInfo> recipes, IPackageRecipeInfo recipe) {
        if (recipe == null) {
            return -1;
        }
        for (int i = 0; i < recipes.size(); i++) {
            if (recipes.get(i).equals(recipe)) {
                return i;
            }
        }
        return -1;
    }
}
