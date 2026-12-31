var builder = WebApplication.CreateBuilder(args);
builder.Logging.SetMinimumLevel(LogLevel.Warning);
var app = builder.Build();
var http = new HttpClient { BaseAddress = new Uri("http://localhost:8080") };

app.MapGet("/cho", async () => await http.GetStringAsync("/cham"));
app.MapGet("/tinh", () =>
{
    int dem = 0;
    for (int i = 2; i <= 100_000; i++)
    {
        bool nt = true;
        for (int j = 2; (long)j * j <= i; j++) if (i % j == 0) { nt = false; break; }
        if (nt) dem++;
    }
    return dem.ToString();
});
app.Run($"http://localhost:{Environment.GetEnvironmentVariable("PORT") ?? "8082"}");
