plugins {
    id("com.android.asset-pack")
}

// On-demand asset pack: Google Play delivers the on-device safety model only when the app asks for it,
// so it does not count toward the install size.
assetPack {
    packName.set("nsfw_model")
    dynamicDelivery {
        deliveryType.set("on-demand")
    }
}
