import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class CheckKey {
    public static void main(String[] args) throws Exception {
        String tenant = "9f4629d4-e1c0-4ffe-9a7e-d4a0c9872d0c";
        String url = "https://login.microsoftonline.com/" + tenant + "/discovery/v2.0/keys";
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        String body = response.body();
        if (body.contains("PcX98GX420T1X6sBDkzhQmqgwMU")) {
            System.out.println("Key found in v2.0 endpoint!");
        } else {
            System.out.println("Key NOT found in v2.0 endpoint.");
        }

        String urlV1 = "https://login.microsoftonline.com/" + tenant + "/discovery/keys";
        HttpRequest requestV1 = HttpRequest.newBuilder().uri(URI.create(urlV1)).build();
        HttpResponse<String> responseV1 = client.send(requestV1, HttpResponse.BodyHandlers.ofString());
        if (responseV1.body().contains("PcX98GX420T1X6sBDkzhQmqgwMU")) {
            System.out.println("Key found in v1.0 endpoint!");
        } else {
            System.out.println("Key NOT found in v1.0 endpoint.");
        }
    }
}
