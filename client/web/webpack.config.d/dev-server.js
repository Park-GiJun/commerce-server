if (config.devServer) {
    config.devServer.port = 19630;
    config.devServer.historyApiFallback = true;
    config.devServer.proxy = [
        {
            context: ["/api"],
            target: process.env.COMMERCE_GATEWAY_URL || "http://localhost:19600",
        },
        {
            context: ["/images/uploads"],
            target: process.env.COMMERCE_IMAGES_URL || "http://127.0.0.1:19641",
            pathRewrite: { "^/images": "" },
            headers: { Host: "commerce-images" },
        },
    ];
}
