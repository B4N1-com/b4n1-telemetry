using System;
using B4n1.Telemetry;

var client = Telemetry.Init(new Options
{
    App = "smoke",
    Url = "http://127.0.0.1:1",
    Timeout = TimeSpan.FromMilliseconds(200),
});
if (client == null)
{
    throw new Exception("the installed SDK returned a nil client");
}
if (client.Stats() == null)
{
    throw new Exception("the installed SDK returned no ledger");
}
Telemetry.Shutdown();
Console.WriteLine("ok");
