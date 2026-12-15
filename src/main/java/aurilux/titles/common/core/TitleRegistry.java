package aurilux.titles.common.core;

import aurilux.titles.api.Title;
import aurilux.titles.common.TitlesMod;
import aurilux.titles.common.network.messages.PacketSyncDatapack;
import com.google.gson.*;
import net.minecraft.DefaultUncaughtExceptionHandler;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModFileInfo;
import net.minecraftforge.forgespi.language.IModInfo;

import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.*;
import java.util.stream.Collectors;

public class TitleRegistry extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private final Map<Title.AwardType, Map<ResourceLocation, Title>> titles = new HashMap<>();

    private static final TitleRegistry INSTANCE = new TitleRegistry();

    private TitleRegistry() {
        super(GSON, TitlesMod.MOD_ID);
        for (Title.AwardType t : Title.AwardType.values()) {
            titles.put(t, new HashMap<>());
        }
    }

    public static TitleRegistry get() {
        return INSTANCE;
    }

    public static void register(AddReloadListenerEvent event) {
        event.addListener(INSTANCE);
    }

    public Map<Title.AwardType, Map<ResourceLocation, Title>> getTitles() {
        return new HashMap<>(titles);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> dataFromMods, ResourceManager resourceManagerIn, ProfilerFiller profilerIn) {
        profilerIn.push("titleLoader");
        titles.values().forEach(Map::clear);

        // Filter the data so that we don't add titles from templates if the mod either doesn't exist or has native titles.
        Map<ResourceLocation, JsonElement> filteredData = dataFromMods.entrySet().stream().filter(e -> {
            String path = e.getKey().getPath();

            // Template title directories are found under Title's data folder, and they all start with an underscore to mark them.
            boolean isTemplate = e.getKey().getNamespace().equals(TitlesMod.MOD_ID) && path.startsWith("_");
            if (isTemplate) {
                int slashIndex = path.indexOf("/");
                String possibleModId = path.substring(1, slashIndex);
                IModFileInfo modFileInfo = ModList.get().getModFileById(possibleModId);
                if (modFileInfo != null) {
                    Path modTitlesPath = modFileInfo.getFile()
                            .findResource(String.format("data/%s/%s", possibleModId, TitlesMod.MOD_ID));
                    return !Files.exists(modTitlesPath);
                }
                return false;
            }
            return true;
        }).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

        // Filter out holiday starter titles depending on config and date
        filteredData = filteredData.entrySet().stream().filter(e -> {
            if (!TitlesConfig.COMMON.enableHolidayTitles.get()) {
                return !e.getKey().getPath().startsWith("holiday");
            }

            //TODO for later holidays
            LocalDateTime now = LocalDateTime.now();
            boolean isXmasTime = now.getMonth() == Month.DECEMBER && now.getDayOfMonth() >= 16
                    || now.getMonth() == Month.JANUARY && now.getDayOfMonth() <= 15;
            boolean isHalloweenTime = now.getMonth() == Month.OCTOBER && now.getDayOfMonth() >= 16
                    || now.getMonth() == Month.NOVEMBER && now.getDayOfMonth() <= 15;

            if (!e.getKey().getPath().startsWith("holiday")) {
                return true;
            }
            return ((isXmasTime && e.getKey().getPath().contains("christmas"))
                    || (isHalloweenTime) && e.getKey().getPath().contains("halloween"));
        }).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));


        // Perform final title processing and add them to the appropriate hashmap.
        Set<String> modsWithNativeTitles = determineModsWithNativeTitles();
        filteredData.forEach((location, element) -> {
            try {
                ResourceLocation processedLocation = processTemplateResource(location, modsWithNativeTitles);
                Title title = loadTitle(processedLocation, element.getAsJsonObject());
                titles.get(title.getType()).put(processedLocation, title);
            }
            catch (IllegalArgumentException | JsonParseException ex) {
                TitlesMod.LOG.error("Parsing error loading title {}: {}", location, ex.getMessage());
            }
        });
        TitlesMod.LOG.debug("Loaded {} titles", titles.size());

        profilerIn.pop();
    }

    private Set<String> determineModsWithNativeTitles() {
        Set<String> set = new HashSet<>();

        for (IModInfo modInfo : ModList.get().getMods()) {
            String modId = modInfo.getModId();
            if (modId.equals("minecraft") || modId.equals("forge") || modId.equals(TitlesMod.MOD_ID)) {
                continue;
            }
            Path modTitlesPath = modInfo.getOwningFile().getFile()
                    .findResource(String.format("data/%s/%s", modId, TitlesMod.MOD_ID));
            if (Files.exists(modTitlesPath)) {
                set.add(modId);
            }
        }
        return set;
    }

    private ResourceLocation processTemplateResource(ResourceLocation location, Set<String> modsWithTitles) {
        String path = location.getPath();
        boolean isTemplate = location.getNamespace().equals(TitlesMod.MOD_ID) && path.startsWith("_");
        if (isTemplate) {
            int slashIndex = path.indexOf("/");
            String possibleModId = path.substring(1, slashIndex);
            if (!modsWithTitles.contains(possibleModId)) {
                String trimmedPath = path.substring(slashIndex + 1);
                return ResourceLocation.fromNamespaceAndPath(possibleModId, trimmedPath);
            }
        }
        return location;
    }

    public Title loadTitle(ResourceLocation res, JsonObject json) {
        json.addProperty("id", res.toString());
        Title.Builder builder = Title.Builder.deserialize(json);

        // EPIC rarity titles are reserved for contributors only. No cheating!
        Rarity rarityRef = builder.getRarity();
        if (rarityRef.equals(Rarity.EPIC)) {
            builder.rarity(Rarity.COMMON);
        }

        return builder.build();
    }

    @OnlyIn(Dist.CLIENT)
    public void processServerData(PacketSyncDatapack msg) {
        titles.values().forEach(Map::clear);
        for (Map.Entry<ResourceLocation, Title> entry : msg.getAllLoadedTitles().entrySet()) {
            var res = entry.getKey();
            var title = entry.getValue();
            titles.get(title.getType()).put(res, title);
        }
        TitlesMod.LOG.debug("Synced {} titles from server", titles.size());
    }

    public void loadContributors() {
        Thread thread = new Thread(this::fetchContributors);
        thread.setName("Titles Contributor Title Thread");
        thread.setDaemon(true);
        thread.setUncaughtExceptionHandler(new DefaultUncaughtExceptionHandler(TitlesMod.LOG));
        thread.start();
    }

    private void fetchContributors() {
        try {
            URL url = new URL("https://raw.githubusercontent.com/Aurilux/Titles/master/contributors.properties");
            Properties props = new Properties();
            InputStreamReader reader = new InputStreamReader(url.openStream());
            props.load(reader);
            createContributorTitles(props);
        }
        catch (IOException e) {
            TitlesMod.LOG.info("Unable to load contributors list. Most likely you're offline or github is down.");
        }
    }

    private void createContributorTitles(Properties props) {
        Title.Builder contributorBuilder = Title.Builder.create(TitlesMod.MOD_ID)
                .type(Title.AwardType.CONTRIBUTOR)
                .rarity(Rarity.EPIC);

        Map<ResourceLocation, Title> contributorTitles = new HashMap<>();
        for(String contributorName : props.stringPropertyNames()) {
            String contributorTitle = props.getProperty(contributorName);
            contributorBuilder.id(TitlesMod.prefix(contributorName.toLowerCase(Locale.ROOT)))
                    .defaultDisplay(contributorTitle);
            Title title = contributorBuilder.build();
            contributorTitles.put(title.getID(), title);
        }
        titles.put(Title.AwardType.CONTRIBUTOR, contributorTitles);
        TitlesMod.LOG.info("Loaded {} contributor titles", contributorTitles.size());
    }
}