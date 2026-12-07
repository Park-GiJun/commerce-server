if (config.devServer) {
    config.devServer.port = 19630;
    config.devServer.historyApiFallback = true;
    config.devServer.proxy = [
        {
            context: ["/api"],
            target: process.env.COMMERCE_GATEWAY_URL || "http://localhost:19600",
        },
    ];
}
