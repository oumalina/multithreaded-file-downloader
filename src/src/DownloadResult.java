package src.src;
public class DownloadResult {

    private final int id;
    private final String url;
    private final String status;
    private final long duration;

    public DownloadResult(
            int id,
            String url,
            String status,
            long duration) {

        this.id = id;
        this.url = url;
        this.status = status;
        this.duration = duration;
    }

    public int getId() {
        return id;
    }

    public String getUrl() {
        return url;
    }

    public String getStatus() {
        return status;
    }

    public long getDuration() {
        return duration;
    }
}