# COM-01 • Isolated Wildlands client checks

The first [1.21.11 Voxy SeedGen run](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/50462879251/job/155707285185) used Fabric Loader 0.17.3 with MixinExtras 0.5.0 in the client. The server used 0.19.5 with MixinExtras 0.5.5. The client failed applying a mixin to Voxy at world join. On [26.3 with DH SeedGen](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/50462886990/job/155707249562), Maven Central returned 429 before the client could launch.

This validation branch reuses the original build artifacts for the dedicated server, checks out each matching source revision to launch the development client and uses the server's tested loader and API. Only dependency failures before startup get a retry. The client must complete the route and save the settings screen and all nine world views. A separate Voxy run acts as a control. Check the actual logs for add-on activity and the screenshots for visible differences. A completed route alone does not verify distant terrain accuracy or cache persistence.

These changes affect test tools only. The minimum supported loader, published JARs and player saves stay unchanged. The [replays](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/workflows/wildlands-clients.yml?query=branch%3Avalidation%2Fwildlands-clients) use fresh copies of a level 3 world with seed 20261013.

## Follow-up checks

On [1.21.11 with Voxy](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/50465919295/job/155715928995) and [with Voxy SeedGen](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/50465919295/job/155715929055), the matched Fabric client completed both sets of ten screenshots. The [26.3 DH SeedGen retry](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/50465919295/job/155715928800) reached Minecraft. SeedGen 0.9.1 could not find the field named worldGeneratorByLevelWrapper as a HashMap on DH 3.4.1. The same error occurred on 1.21.11 and 1.21.1. Test these three clients separately with the DH releases available when SeedGen shipped. Keep 3.4.1 for the standalone DH controls.

The [26.3 Voxy test](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/50462886990/job/155707249589) could not load EGL. Install the EGL libraries in the test runner, retain Mesa diagnostics and try both Voxy profiles again. This does not change the player's graphics settings.
