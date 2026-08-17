plugins {
    id("st.evening.mc.prelude.build") version "1.0.0"
}

group = "st.evening.mc.blockitemtweaker"
version = "1.0.0"

preludeBuild {
    modId = "blockitemtweaker"
    mod {
        constantsClass = "BlockItemTweakerConsts"
        loadingPluginClass = "BlockItemTweakerLoadingPlugin"
    }
    minecraft {
        mcVersion = "1.12.2"
        deobf {
            mappingsChannel = "stable"
            mappingsVersion = "39"
        }
    }
    presets {
        mixin {
            enable = true
        }
    }
}
