import java.io.Serializable;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

enum MediaType { IMAGE, VIDEO, AUDIO, OTHER }
final class MediaItem implements Serializable {
    private final String id;
    private final String filePath;
    private final MediaType type;

    private String title;
    private String description;
    private LocalDate createdDate;
    private final Set<String> tags = new HashSet<>();

    public MediaItem(String filePath, MediaType type) {
        this.id = UUID.randomUUID().toString();
        this.filePath = Objects.requireNonNull(filePath);
        this.type = Objects.requireNonNull(type);
        this.title = guessTitleFromPath(filePath);
        this.description = "";
        this.createdDate = LocalDate.now();
    }

    private String guessTitleFromPath(String path) {
        int slash = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        String name = (slash >= 0) ? path.substring(slash + 1) : path;
        int dot = name.lastIndexOf('.');
        return (dot > 0) ? name.substring(0, dot) : name;
    }

    public String getId() { return id; }
    public String getFilePath() { return filePath; }
    public MediaType getType() { return type; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public LocalDate getCreatedDate() { return createdDate; }
    public Set<String> getTags() { return Collections.unmodifiableSet(tags); }

    public void setTitle(String title) { this.title = Objects.requireNonNullElse(title, ""); }
    public void setDescription(String description) { this.description = Objects.requireNonNullElse(description, ""); }
    public void setCreatedDate(LocalDate createdDate) { this.createdDate = Objects.requireNonNull(createdDate); }

    public void addTag(String tag) {
        if (tag == null) return;
        String t = tag.trim().toLowerCase();
        if (!t.isEmpty()) tags.add(t);
    }

    public void removeTag(String tag) {
        if (tag == null) return;
        tags.remove(tag.trim().toLowerCase());
    }

    @Override
    public String toString() {
        return "MediaItem{" +
                "id='" + id + '\'' +
                ", type=" + type +
                ", title='" + title + '\'' +
                ", tags=" + tags +
                ", filePath='" + filePath + '\'' +
                '}';
    }
}

final class SearchQuery {
    public final String keyword;          // match in title/description/path
    public final Set<String> tagFilters;  // must contain all tags
    public final MediaType typeFilter;    // optional
    public final LocalDate fromDate;      // optional
    public final LocalDate toDate;        // optional

    public SearchQuery(String keyword, Set<String> tagFilters, MediaType typeFilter,
                       LocalDate fromDate, LocalDate toDate) {
        this.keyword = (keyword == null) ? "" : keyword.trim().toLowerCase();
        this.tagFilters = (tagFilters == null) ? Set.of() : tagFilters.stream()
                .filter(Objects::nonNull)
                .map(t -> t.trim().toLowerCase())
                .filter(t -> !t.isEmpty())
                .collect(Collectors.toSet());
        this.typeFilter = typeFilter;
        this.fromDate = fromDate;
        this.toDate = toDate;
    }

    public boolean matches(MediaItem item) {
        if (item == null) return false;

        if (typeFilter != null && item.getType() != typeFilter) return false;

        LocalDate d = item.getCreatedDate();
        if (fromDate != null && d.isBefore(fromDate)) return false;
        if (toDate != null && d.isAfter(toDate)) return false;

        if (!tagFilters.isEmpty() && !item.getTags().containsAll(tagFilters)) return false;

        if (!keyword.isEmpty()) {
            String hay = (item.getTitle() + " " + item.getDescription() + " " + item.getFilePath()).toLowerCase();
            return hay.contains(keyword);
        }
        return true;
    }
}
final class Catalog {
    private final List<MediaItem> items = new ArrayList<>();

    public MediaItem addItem(String filePath, MediaType type) {
        MediaItem item = new MediaItem(filePath, type);
        items.add(item);
        return item;
    }

    public List<MediaItem> listAll() {
        return Collections.unmodifiableList(items);
    }

    public Optional<MediaItem> findById(String id) {
        return items.stream().filter(i -> i.getId().equals(id)).findFirst();
    }

    public List<MediaItem> search(SearchQuery query) {
        return items.stream().filter(query::matches).collect(Collectors.toList());
    }
}

public class MediaHubModuleDemo {
    public static void main(String[] args) {
        Catalog catalog = new Catalog();

        MediaItem a = catalog.addItem("C:\\media\\photos\\sunset.jpg", MediaType.IMAGE);
        a.addTag("nature"); a.addTag("sunset"); a.setDescription("Beach sunset photo");

        MediaItem b = catalog.addItem("C:\\media\\videos\\event_clip.mp4", MediaType.VIDEO);
        b.addTag("event"); b.addTag("reel");

        MediaItem c = catalog.addItem("C:\\media\\audio\\podcast_intro.mp3", MediaType.AUDIO);
        c.addTag("audio"); c.addTag("intro");

        // Example search: keyword "event" + type VIDEO
        SearchQuery q1 = new SearchQuery("event", Set.of(), MediaType.VIDEO, null, null);
        System.out.println("Search result (keyword=event, type=VIDEO):");
        catalog.search(q1).forEach(System.out::println);

        // Example search: tag filter "nature"
        SearchQuery q2 = new SearchQuery("", Set.of("nature"), null, null, null);
        System.out.println("\nSearch result (tag=nature):");
        catalog.search(q2).forEach(System.out::println);
    }
}





