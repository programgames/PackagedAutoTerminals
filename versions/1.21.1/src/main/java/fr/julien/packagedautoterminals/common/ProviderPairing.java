package fr.julien.packagedautoterminals.common;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import thelm.packagedauto.api.IPackageRecipeInfo;

/**
 * Groups the machines that work together.
 *
 * <p>The player creates a pair of recipe holders, then adds the same recipes to both over
 * time. The terminal must therefore show a recipe **only once**, and apply every edit to
 * both sides.
 *
 * <p>The grouping criterion is **carrying exactly the same recipes**. Sharing one recipe is
 * not enough: on a real network a common package soldered several pairs into a single blob of
 * six machines or more.
 *
 * <p>Consequence, accepted on purpose: a pair whose two sides no longer carry the same
 * recipes splits into two rows. The player joins them again by naming them, which is the
 * explicit link of {@link #mergeNamed}.
 */
public final class ProviderPairing {

    private ProviderPairing() {}

    /**
     * What the one button of a group row offers.
     *
     * <p>It only ever adds. A holder sent back to the network keeps its recipes, and the
     * terminal only takes blank holders from the network: no button could put it in again.
     */
    public enum Fix { NONE, INSERT_HOLDERS, REPAIR }

    /**
     * State of a group, as its chip says it. The first one that applies wins, in this order.
     */
    public enum State {
        MISSING_ROLE, INACTIVE, EMPTY, NO_HOLDER, UNEVEN, HEALTHY;

        /**
         * Does the group need the player?
         *
         * <p>A group with no recipe at all is a group the player has not started yet, which
         * is not a fault.
         */
        public boolean isProblem() {
            return this != EMPTY && this != HEALTHY;
        }
    }

    /** A group: the paired machines, and the union of their recipes. */
    public static final class Group {

        public final List<ProviderSnapshot> machines = new ArrayList<>();
        public final List<IPackageRecipeInfo> recipes = new ArrayList<>();

        /** Machines that carry this recipe. */
        public List<ProviderSnapshot> carriers(IPackageRecipeInfo recipe) {
            List<ProviderSnapshot> carriers = new ArrayList<>();
            for (ProviderSnapshot machine : machines) {
                if (contains(machine, recipe)) {
                    carriers.add(machine);
                }
            }
            return carriers;
        }

        /**
         * Is this recipe complete, hence runnable by AE2?
         *
         * <p>It is, when the group carries a self-sufficient role, or when the recipe sits
         * in both a Packager and an Unpackager.
         */
        public boolean isComplete(IPackageRecipeInfo recipe) {
            boolean packager = false;
            boolean unpackager = false;
            for (ProviderSnapshot machine : carriers(recipe)) {
                if (machine.role == ProviderRole.COMPLETE || machine.role == ProviderRole.UNKNOWN) {
                    return true;
                }
                packager |= machine.role == ProviderRole.PACKAGER;
                unpackager |= machine.role == ProviderRole.UNPACKAGER;
            }
            return packager && unpackager;
        }

        /** Role missing for this recipe, or {@code null} when it is complete. */
        public ProviderRole missingRole(IPackageRecipeInfo recipe) {
            if (isComplete(recipe)) {
                return null;
            }
            for (ProviderSnapshot machine : carriers(recipe)) {
                if (machine.role.needsPartner()) {
                    return machine.role.partner();
                }
            }
            return null;
        }

        /** Name given by the player, or {@code null}. The first one found wins. */
        public String customName() {
            for (ProviderSnapshot machine : machines) {
                if (machine.customName != null && !machine.customName.isEmpty()) {
                    return machine.customName;
                }
            }
            return null;
        }

        /** Is the group exactly one Packager and Unpackager pair? */
        public boolean isPair() {
            if (machines.size() != 2) {
                return false;
            }
            ProviderRole first = machines.get(0).role;
            ProviderRole second = machines.get(1).role;
            return first.needsPartner() && second == first.partner();
        }

        /** Name of the single machine in the group. */
        public String singleName() {
            Set<String> names = new LinkedHashSet<>();
            for (ProviderSnapshot machine : machines) {
                names.add(machine.name);
            }
            return names.iterator().next();
        }

        /** Distinct machines, for the tooltip. */
        public int size() {
            return machines.size();
        }

        /** Does a machine of this group still wait for a recipe holder? */
        public boolean needsHolder() {
            for (ProviderSnapshot machine : machines) {
                if (!machine.holderPresent) {
                    return true;
                }
            }
            return false;
        }

        /** Recipes of the group that only one side carries. */
        public int unevenCount() {
            int uneven = 0;
            for (IPackageRecipeInfo recipe : recipes) {
                if (!isComplete(recipe)) {
                    uneven++;
                }
            }
            return uneven;
        }

        /**
         * The holders come first, then the repair, in the order of {@link #state()}.
         *
         * <p>The repair takes a blank holder only when {@code pullHolderFromNetwork} allows it
         * ({@code RecipeWriter.takeBlankHolder}), and the client does not know that server
         * setting. The insertion button takes one in both settings.
         *
         * <p>The repair copies a recipe into the machines of this group only. A group that
         * holds a single role has no other side to copy to: the repair would write nothing.
         */
        public Fix fix() {
            if (needsHolder()) {
                return Fix.INSERT_HOLDERS;
            }
            return unevenCount() > 0 && missingRoleOf(this) == null ? Fix.REPAIR : Fix.NONE;
        }

        /** The chip, its colour and the "problems only" filter all read this one state. */
        public State state() {
            if (missingRoleOf(this) != null) {
                return State.MISSING_ROLE;
            }
            for (ProviderSnapshot machine : machines) {
                if (!machine.active) {
                    return State.INACTIVE;
                }
            }
            if (recipes.isEmpty()) {
                return State.EMPTY;
            }
            if (needsHolder()) {
                return State.NO_HOLDER;
            }
            return unevenCount() > 0 ? State.UNEVEN : State.HEALTHY;
        }
    }

    /**
     * Builds the groups.
     *
     * <p>Every machine starts alone, then joins the group that carries **exactly** its
     * recipes. No cascade is possible: two groups never hold the same set, because the second
     * machine would already have joined the first one.
     */
    public static List<Group> group(List<ProviderSnapshot> providers) {
        List<Group> groups = new ArrayList<>();

        for (ProviderSnapshot provider : providers) {
            Group target = null;
            for (Group group : groups) {
                if (sameRecipes(group, provider)) {
                    target = group;
                    break;
                }
            }
            if (target == null) {
                target = new Group();
                groups.add(target);
            }

            target.machines.add(provider);
            for (IPackageRecipeInfo recipe : provider.recipes) {
                addDistinct(target.recipes, recipe);
            }
        }

        // The name comes first: it is the only link the player set themselves.
        mergeNamed(groups);
        mergeLonePartners(groups);
        mergeEmptyPair(groups);
        return groups;
    }

    /**
     * Joins the machines the player has named together.
     *
     * <p>The name is written on **every** machine of the group at naming time. Two machines
     * that carry the same name are therefore paired by the player's decision, never by
     * deduction.
     *
     * <p>This link survives where recipe sharing does not. Without it, a pair whose last
     * recipe is removed splits into two rows, and a network holding a third machine of the
     * same role forbids any automatic reunion: the choice would be ambiguous. The name
     * removes the ambiguity.
     */
    private static void mergeNamed(List<Group> groups) {
        Map<String, Group> byName = new LinkedHashMap<>();
        for (Group group : new ArrayList<>(groups)) {
            String name = group.customName();
            if (name == null) {
                continue;
            }
            Group first = byName.get(name);
            if (first == null) {
                byName.put(name, group);
                continue;
            }
            first.machines.addAll(group.machines);
            for (IPackageRecipeInfo recipe : group.recipes) {
                addDistinct(first.recipes, recipe);
            }
            groups.remove(group);
        }
    }

    /**
     * Attaches an empty machine to the group that is waiting for exactly its role.
     *
     * <p>A common case, and a confusing one without this rule: the player encoded a recipe
     * in the Unpackager, but not yet in the Packager. The two share no recipe, form two
     * groups, and each one complains about the other being absent while they sit side by
     * side.
     *
     * <p>After attaching, the header stops reporting a missing role, because the group does
     * carry both machines. Only the **recipe** stays flagged in red, because it is still on
     * one side only. That is exactly the useful piece of information.
     *
     * <p>The merge only happens when the choice is certain: a single empty machine of that
     * role, and a single group waiting for it.
     */
    private static void mergeLonePartners(List<Group> groups) {
        for (ProviderRole role : new ProviderRole[] {ProviderRole.PACKAGER, ProviderRole.UNPACKAGER}) {
            Group candidate = null;
            Group needy = null;
            int candidates = 0;
            int needies = 0;

            for (Group group : groups) {
                if (group.recipes.isEmpty() && group.machines.size() == 1
                        && group.machines.get(0).role == role) {
                    candidate = group;
                    candidates++;
                } else if (missingRoleOf(group) == role) {
                    needy = group;
                    needies++;
                }
            }

            if (candidates == 1 && needies == 1) {
                needy.machines.addAll(candidate.machines);
                groups.remove(candidate);
            }
        }
    }

    /**
     * Joins a brand new pair, whose two recipe holders are still empty.
     *
     * <p>With no recipe, none can be shared: the two machines would form two groups, and the
     * terminal would show two rows for what is already a pair. The merge only happens when
     * the choice is certain: exactly one empty group of each role. Beyond that, we do not
     * guess.
     */
    private static void mergeEmptyPair(List<Group> groups) {
        Group packager = null;
        Group unpackager = null;

        for (Group group : groups) {
            if (!group.recipes.isEmpty() || group.machines.size() != 1) {
                continue;
            }
            ProviderRole role = group.machines.get(0).role;
            if (role == ProviderRole.PACKAGER) {
                if (packager != null) {
                    return;
                }
                packager = group;
            } else if (role == ProviderRole.UNPACKAGER) {
                if (unpackager != null) {
                    return;
                }
                unpackager = group;
            }
        }

        if (packager != null && unpackager != null) {
            packager.machines.addAll(unpackager.machines);
            groups.remove(unpackager);
        }
    }

    /** Group that contains this machine, or {@code null}. */
    public static Group groupOf(List<Group> groups, String dimension, net.minecraft.core.BlockPos pos) {
        for (Group group : groups) {
            for (ProviderSnapshot machine : group.machines) {
                if (machine.dimension.equals(dimension) && machine.pos.equals(pos)) {
                    return group;
                }
            }
        }
        return null;
    }

    /**
     * Lone machine of the missing role, when the group has no partner yet.
     *
     * <p>A common case: the player has just placed a pair, encodes the first recipe, and the
     * two recipe holders share nothing yet. When the network holds a single machine of the
     * missing role, there is no ambiguity: that is the one.
     *
     * @return the machine, or {@code null} when the choice would be ambiguous.
     */
    public static ProviderSnapshot findLonePartner(List<ProviderSnapshot> all, Group group,
                                                   ProviderRole missing) {
        if (missing == null) {
            return null;
        }
        ProviderSnapshot found = null;
        for (ProviderSnapshot candidate : all) {
            if (candidate.role != missing || group.machines.contains(candidate)) {
                continue;
            }
            if (found != null) {
                // Several candidates: we do not guess.
                return null;
            }
            found = candidate;
        }
        return found;
    }

    /**
     * Role absent from the group, while one of its machines expects it.
     *
     * <p>A group **with no recipe at all** misses nothing: the player has just placed the
     * machines and encoded nothing yet. Reporting an absence at that point would make no
     * sense.
     */
    public static ProviderRole missingRoleOf(Group group) {
        if (group.recipes.isEmpty()) {
            return null;
        }
        boolean packager = false;
        boolean unpackager = false;
        for (ProviderSnapshot machine : group.machines) {
            if (machine.role == ProviderRole.COMPLETE || machine.role == ProviderRole.UNKNOWN) {
                return null;
            }
            packager |= machine.role == ProviderRole.PACKAGER;
            unpackager |= machine.role == ProviderRole.UNPACKAGER;
        }
        if (packager && !unpackager) {
            return ProviderRole.UNPACKAGER;
        }
        return unpackager && !packager ? ProviderRole.PACKAGER : null;
    }

    /**
     * Does the machine carry exactly the recipes of the group?
     *
     * <p>An empty machine never matches. Otherwise every empty machine of the network would
     * land in the same group. Empty machines are handled by {@link #mergeLonePartners} and
     * {@link #mergeEmptyPair}, which only merge when the choice is certain.
     *
     * <p>A holder can list the same recipe twice. The comparison therefore counts the
     * **distinct** recipes on both sides.
     */
    private static boolean sameRecipes(Group group, ProviderSnapshot provider) {
        if (provider.recipes.isEmpty() || group.recipes.isEmpty()) {
            return false;
        }
        if (distinctCount(provider.recipes) != group.recipes.size()) {
            return false;
        }
        for (IPackageRecipeInfo recipe : provider.recipes) {
            if (!knows(group.recipes, recipe)) {
                return false;
            }
        }
        return true;
    }

    private static boolean knows(List<IPackageRecipeInfo> recipes, IPackageRecipeInfo recipe) {
        for (IPackageRecipeInfo known : recipes) {
            if (known.equals(recipe)) {
                return true;
            }
        }
        return false;
    }

    private static int distinctCount(List<IPackageRecipeInfo> recipes) {
        List<IPackageRecipeInfo> distinct = new ArrayList<>();
        for (IPackageRecipeInfo recipe : recipes) {
            addDistinct(distinct, recipe);
        }
        return distinct.size();
    }

    private static boolean contains(ProviderSnapshot machine, IPackageRecipeInfo recipe) {
        for (IPackageRecipeInfo known : machine.recipes) {
            if (known.equals(recipe)) {
                return true;
            }
        }
        return false;
    }

    private static void addDistinct(List<IPackageRecipeInfo> recipes, IPackageRecipeInfo recipe) {
        for (IPackageRecipeInfo known : recipes) {
            if (known.equals(recipe)) {
                return;
            }
        }
        recipes.add(recipe);
    }
}
