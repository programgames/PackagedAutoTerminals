package fr.julien.packagedautoterminals.client;

import java.util.*;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import fr.julien.packagedautoterminals.common.*;
import thelm.packagedauto.api.*;

/** Decodes each shared recipe list once per menu revision. */
final class TerminalListing {
    record Row(String name, ItemStack icon, String status, boolean warning, String hint,
               ProviderPairing.Group group, List<BlockPos> positions, String dimension) {}
    record Target(ProviderSnapshot provider, int recipe) {}
    final Map<Row, Target> targets = new IdentityHashMap<>();
    final List<ProviderPairing.Group> groups;
    final List<MachineSnapshot> machines = new ArrayList<>();
    final Map<IPackageRecipeType, Integer> counts = new LinkedHashMap<>();
    final int providerCount;
    final int recipeCount;

    TerminalListing(Map<String, CompoundTag> rows, net.minecraft.core.HolderLookup.Provider registries) {
        List<ProviderSnapshot> providers = new ArrayList<>();
        Map<String, List<IPackageRecipeInfo>> recipes = new HashMap<>();
        for (String key : new TreeSet<>(rows.keySet())) {
            CompoundTag tag = rows.get(key);
            BlockPos pos = BlockPos.of(tag.getLong("pos"));
            String dimension = tag.getString("dimension");
            String name = I18n.get(tag.getString("name"));
            if (key.startsWith("m/")) {
                machines.add(new MachineSnapshot(name, ItemStack.parseOptional(registries, tag.getCompound("icon")), dimension, pos,
                        tag.getString("class"), tag.getBoolean("active"), tag.getBoolean("busy")));
            } else if (key.startsWith("p/")) {
                var provider = new ProviderSnapshot();
                provider.name = name;
                provider.customName = tag.getString("customName");
                provider.dimension = dimension;
                provider.pos = pos;
                provider.icon = ResourceLocation.tryParse(tag.getString("icon"));
                provider.role = ProviderRole.valueOf(tag.getString("role"));
                provider.active = tag.getBoolean("active");
                provider.holderPresent = tag.getBoolean("holder");
                var listKey = tag.getString("list");
                if (rows.containsKey(listKey)) {
                    provider.recipes.addAll(recipes.computeIfAbsent(listKey, id -> PackagedAutoApi.instance()
                            .miscHelper().loadRecipeList(rows.get(id).getList("recipes", 10), registries)));
                }
                providers.add(provider);
            }
        }
        groups = ProviderPairing.group(providers);
        providerCount = providers.size();
        recipeCount = groups.stream().mapToInt(g -> g.recipes.size()).sum();
        for (var group : groups) for (var recipe : group.recipes) counts.merge(recipe.getRecipeType(), 1, Integer::sum);
    }

    static String label(String key, Object... args) {
        return I18n.get("gui.packagedautoterminals." + key, args);
    }

    static String quantity(int count) {
        return label(count == 1 ? "recipe" : "recipes", count);
    }

    static String key(ProviderPairing.Group group) {
        var anchor = group.machines.get(0);
        return anchor.dimension + "/" + anchor.pos.asLong();
    }

    private static String title(ProviderPairing.Group group) {
        if (group.customName() != null) return group.customName();
        if (group.isPair()) return label("pair");
        return group.size() == 1 ? group.singleName() : label("group_of", group.size());
    }

    private static String status(ProviderPairing.Group group) {
        return switch (group.state()) {
            case INACTIVE -> label("inactive");
            case NO_HOLDER -> label("no_holder");
            case EMPTY -> label("no_recipe_yet");
            case UNEVEN -> label("group_uneven", group.unevenCount());
            case MISSING_ROLE -> label(ProviderPairing.missingRoleOf(group) == ProviderRole.PACKAGER
                    ? "missing_packager" : "missing_unpackager");
            case HEALTHY -> quantity(group.recipes.size());
        };
    }

    private static boolean contains(String haystack, String needle) {
        return haystack.toLowerCase(Locale.ROOT).contains(needle);
    }

    private static boolean matches(IPackageRecipeInfo recipe, SearchQuery query) {
        var outputs = recipe.getOutputs();
        String type = recipe.getRecipeType().getName().toString();
        return query.types.stream().allMatch(t -> contains(type,t))
                && query.mods.stream().allMatch(mod -> outputs.stream().anyMatch(stack ->
                        contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace(),mod)))
                && query.text.stream().allMatch(word -> outputs.stream().anyMatch(stack ->
                        contains(stack.getHoverName().getString(),word)));
    }

    private static IPackageRecipeType crafterType(ProviderPairing.Group group) {
        IPackageRecipeType found=null;
        String machine=null;
        for (var recipe:group.recipes) {
            var type=recipe.getRecipeType();
            var next=CrafterTypes.machineClassFor(type);
            if (next==null) continue;
            if (machine!=null && !machine.equals(next)) return null;
            machine=next;
            found=type;
        }
        return found;
    }

    private static String crafterName(ProviderPairing.Group group) {
        var icon=CrafterTypes.iconFor(crafterType(group));
        return icon.isEmpty()?"":icon.getHoverName().getString();
    }

    record CrafterBadge(ItemStack icon,boolean present) {}
    final Map<ProviderPairing.Group,CrafterBadge> badges=new IdentityHashMap<>();

    List<Row> patterns(SearchQuery query, Set<String> expanded, boolean problems, int sort) {
        targets.clear();
        Comparator<ProviderPairing.Group> order = Comparator.comparing(TerminalListing::title, String.CASE_INSENSITIVE_ORDER);
        if (sort == 1) order = Comparator.comparing(TerminalListing::crafterName, String.CASE_INSENSITIVE_ORDER).thenComparing(order);
        if (sort == 2) order = Comparator.<ProviderPairing.Group>comparingInt(g -> g.recipes.size()).reversed().thenComparing(order);
        List<Row> rows = new ArrayList<>();
        for (var group : groups.stream().sorted(order).toList()) {
            boolean warning = group.state().isProblem();
            if (problems && !warning) continue;
            String name = title(group);
            boolean titleMatches = query.mods.isEmpty() && query.types.isEmpty() && query.text.stream().allMatch(s -> contains(name,s));
            var found = group.recipes.stream().filter(r -> titleMatches || matches(r,query)).toList();
            if (!titleMatches && found.isEmpty()) continue;
            var first = group.machines.get(0);
            var positions = group.machines.stream().filter(m -> m.dimension.equals(first.dimension)).map(m -> m.pos).toList();
            String hint = label("expand_hint");
            if (group.state() == ProviderPairing.State.MISSING_ROLE) hint = label("join_hint");
            var type=crafterType(group);
            var icon=CrafterTypes.iconFor(type);
            if (!icon.isEmpty()) {
                boolean present=machines.stream().anyMatch(m -> m.machineClass().equals(CrafterTypes.machineClassFor(type)));
                badges.put(group,new CrafterBadge(icon,present));
                hint+="\n"+label(present?"machine_used":"machine_absent",icon.getHoverName().getString());
            }
            rows.add(new Row(name,new ItemStack(BuiltInRegistries.ITEM.get(first.icon)),status(group),warning,hint,group,positions,first.dimension));
            targets.put(rows.get(rows.size()-1),new Target(first,-1));
            if (!query.isEmpty() || expanded.contains(key(group))) {
                for (var recipe : found) {
                    var outputs = recipe.getOutputs();
                    var resultIcon = outputs.stream().filter(s -> !s.isEmpty()).findFirst().orElse(ItemStack.EMPTY);
                    String output = outputs.stream().filter(s -> !s.isEmpty()).map(s -> s.getCount() + " × " + s.getHoverName().getString())
                            .collect(java.util.stream.Collectors.joining(", "));
                    var missing = group.missingRole(recipe);
                    String help = missing == null ? recipe.getRecipeType().getName().toString()
                            : label("missing_help",label(missing == ProviderRole.PACKAGER ? "role_packager" : "role_unpackager"));
                    rows.add(new Row(output.isEmpty() ? label("no_output") : output,resultIcon,recipe.getRecipeType().getShortDisplayName().getString(),missing != null,help,null,List.of(),""));
                    var carrier = group.carriers(recipe).get(0);
                    targets.put(rows.get(rows.size()-1),new Target(carrier,carrier.recipes.indexOf(recipe)));
                }
            }
        }
        return rows;
    }

    List<Row> machineRows(SearchQuery query, boolean problems, int sort) {
        List<Row> result = new ArrayList<>();
        Set<String> present = new HashSet<>();
        Map<String,Integer> byClass = new HashMap<>();
        machines.forEach(m -> present.add(m.machineClass()));
        counts.forEach((type,count) -> {
            String machine = CrafterTypes.machineClassFor(type);
            byClass.merge(machine,count,Integer::sum);
            if (CrafterTypes.isDiagnosable(type) && !present.contains(machine)) {
                String typeName = type.getShortDisplayName().getString();
                if (query.text.stream().allMatch(w -> contains(typeName,w)) && query.types.stream().allMatch(w -> contains(type.getName().toString(),w))
                        && query.mods.isEmpty()) result.add(new Row(label("orphan",typeName),CrafterTypes.iconFor(type),"",true,label("orphan_help"),null,List.of(),""));
            }
        });
        Comparator<MachineSnapshot> order = Comparator.comparing(MachineSnapshot::name,String.CASE_INSENSITIVE_ORDER);
        if (sort == 2) order = Comparator.<MachineSnapshot>comparingInt(m -> byClass.getOrDefault(m.machineClass(),0)).reversed().thenComparing(order);
        for (boolean routers : List.of(false,true)) {
            var section = new ArrayList<Row>();
            for (var m : machines.stream().sorted(order).toList()) {
                if (CrafterTypes.isRouter(m.machineClass()) != routers || !query.text.stream().allMatch(w -> contains(m.name(),w))) continue;
                if (!query.mods.stream().allMatch(w -> contains(BuiltInRegistries.ITEM.getKey(m.icon().getItem()).getNamespace(),w))) continue;
                if (!query.types.stream().allMatch(w -> counts.keySet().stream().anyMatch(type ->
                        m.machineClass().equals(CrafterTypes.machineClassFor(type)) && contains(type.getName().toString(),w)))) continue;
                int count = byClass.getOrDefault(m.machineClass(),0);
                boolean warning = !m.active() || (!routers && count == 0 && !m.busy());
                if (problems && !warning) continue;
                String state = !m.active() ? label("inactive") : m.busy() ? label("busy") : routers ? "" :
                        count == 0 ? label("crafter_unused") : quantity(count);
                section.add(new Row(m.name(),m.icon(),state,warning,label("locate_hint"),null,List.of(m.pos()),m.dimension()));
            }
            if (!section.isEmpty()) {
                result.add(new Row(label(routers ? "section_routers" : "section_crafters"),ItemStack.EMPTY,"",false,"",null,List.of(),""));
                result.addAll(section);
            }
        }
        return result;
    }
}
