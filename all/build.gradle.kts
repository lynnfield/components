plugins {
    `component-plugin`
}

// Everything except `test`, for apps that don't want to list the modules one by one.
kotlin {
    sourceSets {
        commonMain {
            dependencies {
                api(projects.action)
                api(projects.annotations)
                api(projects.combine)
                api(projects.onDemandFeature)
                api(projects.oneOf)
                api(projects.parallel)
                api(projects.showProgress)
                api(projects.`try`)
                api(projects.tryAgain)
                api(projects.uistate)
                api(projects.updateLoop)
                api(projects.whileActive)
            }
        }
    }
}
