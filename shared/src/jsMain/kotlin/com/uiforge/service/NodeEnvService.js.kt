package com.uiforge.service

import com.uiforge.model.gameproject.NodeEnvStatus

actual fun createNodeEnvService(): NodeEnvService = object : NodeEnvService {
    override suspend fun checkNodeEnv(): NodeEnvStatus = NodeEnvStatus()
}
