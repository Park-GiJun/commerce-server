pluginManagement {
    includeBuild("build-logic")
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

rootProject.name = "commerce-server"

include("libs:kernel")
include("libs:shared")
include("libs:contracts")

include("platform:config-server")
include("platform:discovery-server")
include("platform:api-gateway")

include("services:user-service")
include("services:catalog-service")
include("services:inventory-service")
include("services:cart-service")
include("services:order-service")
include("services:payment-service")
include("services:shipping-service")
include("services:display-service")
