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
    dependencies {
        mixinBooterVersion = "10.7"
    }
    presets {
        mixin {
            enable = true
            mixinConfigs = emptyList()
        }
    }
}

dependencies {
    annotationProcessor("org.ow2.asm:asm-debug-all:5.2")
    annotationProcessor("com.google.guava:guava:32.1.2-jre")
    annotationProcessor("com.google.code.gson:gson:2.8.9")
}
