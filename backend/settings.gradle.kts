plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "pona"

include("inventory-service")
include("member-service")
include("order-service")
include("payment-service")
include("product-service")
