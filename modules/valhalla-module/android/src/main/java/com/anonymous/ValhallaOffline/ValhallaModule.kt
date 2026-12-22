package com.anonymous.ValhallaOffline

import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition
import dalvik.system.DexFile
import java.io.File

class ValhallaModule : Module() {
  private var valhallaInstance: Any? = null
  private var moshiInstance: Any? = null

  override fun definition() = ModuleDefinition {
    Name("ValhallaModule")

    Function("init") { configJson: String ->
      val success: Boolean = try {
        val context = appContext.reactContext 
          ?: throw Exception("React Native context unavailable")

        val filesDir = context.filesDir
        val configFile = File(filesDir, "valhalla.json")
        configFile.writeText(configJson)

        val dexFile = DexFile(context.packageCodePath)
        val iter = dexFile.entries()

        var configClass: Class<*>? = null
        var configManagerClass: Class<*>? = null
        var valhallaFileClass: Class<*>? = null
        var valhallaClass: Class<*>? = null

        while (iter.hasMoreElements()) {
          val className = iter.nextElement()
          if (!className.contains("$")) {
            if (className.endsWith("ValhallaConfig") && configClass == null) {
              try { configClass = Class.forName(className) } catch (_: Throwable) {}
            }
            if (className.endsWith("ValhallaConfigManager") && configManagerClass == null) {
              try { configManagerClass = Class.forName(className) } catch (_: Throwable) {}
            }
            if (className.endsWith("ValhallaFile") && valhallaFileClass == null) {
              try { valhallaFileClass = Class.forName(className) } catch (_: Throwable) {}
            }
            if (className.endsWith("com.valhalla.valhalla.Valhalla") && valhallaClass == null) {
              try { valhallaClass = Class.forName(className) } catch (_: Throwable) {}
            }
          }
        }

        if (valhallaClass == null) valhallaClass = Class.forName("com.valhalla.valhalla.Valhalla")

        if (configClass == null) throw Exception("ValhallaConfig class not found.")
        if (configManagerClass == null) throw Exception("ValhallaConfigManager class not found.")
        if (valhallaFileClass == null) throw Exception("ValhallaFile class not found.")

        val moshiBuilderClass = Class.forName("com.squareup.moshi.Moshi\$Builder")
        val moshiBuilder = moshiBuilderClass.getDeclaredConstructor().newInstance()

        val kotlinFactoryClass = Class.forName("com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory")
        val kotlinFactoryInstance = kotlinFactoryClass.getDeclaredConstructor().newInstance()

        val addMethod = moshiBuilderClass.getMethod("add", Class.forName("com.squareup.moshi.JsonAdapter\$Factory"))
        addMethod.invoke(moshiBuilder, kotlinFactoryInstance)

        val moshiClass = Class.forName("com.squareup.moshi.Moshi")
        moshiInstance = moshiBuilderClass.getMethod("build").invoke(moshiBuilder)

        val adapterMethod = moshiClass.getMethod("adapter", Class::class.java)
        val adapter = adapterMethod.invoke(moshiInstance, configClass)
        val fromJsonMethod = adapter.javaClass.getMethod("fromJson", String::class.java)
        val configInstance = fromJsonMethod.invoke(adapter, configJson)
          ?: throw Exception("Failed to parse Valhalla config from JSON")

        val valhallaFileConstructor = valhallaFileClass.getConstructor(
          android.content.Context::class.java,
          String::class.java,
          File::class.java
        )
        val valhallaFileInstance = valhallaFileConstructor.newInstance(context, "valhalla.json", filesDir)

        val configManagerConstructor = configManagerClass.getConstructor(
          android.content.Context::class.java,
          valhallaFileClass,
          moshiClass
        )
        val configManagerInstance = configManagerConstructor.newInstance(context, valhallaFileInstance, moshiInstance)

        val constructor = valhallaClass!!.constructors.firstOrNull { c -> c.parameterTypes.size == 4 }
          ?: throw Exception("Valhalla 4-argument constructor not found")

        valhallaInstance = constructor.newInstance(context, configInstance, configManagerInstance, moshiInstance)
        true
      } catch (e: Throwable) {
        var cause: Throwable? = e
        while (cause is java.lang.reflect.InvocationTargetException) {
          cause = cause.targetException
        }
        throw Exception("Valhalla Init Failed [${cause?.javaClass?.simpleName}]: ${cause?.message}")
      }
      success
    }

    Function("route") { requestJson: String ->
      val instance = valhallaInstance 
        ?: throw Exception("Valhalla engine is not initialized. Call init() first.")
      val moshi = moshiInstance 
        ?: throw Exception("Moshi instance unavailable.")
      
      val routeResponse: String = try {
        // Dynamically find the route method and inspect its required parameter class
        val routeMethod = instance::class.java.methods.firstOrNull { it.name == "route" && it.parameterTypes.size == 1 }
          ?: throw Exception("route method with 1 parameter not found")
        
        val expectedParamClass = routeMethod.parameterTypes[0]

        // Deserialize the incoming JSON directly into the expected request class
        val moshiClass = Class.forName("com.squareup.moshi.Moshi")
        val adapterMethod = moshiClass.getMethod("adapter", Class::class.java)
        val adapter = adapterMethod.invoke(moshi, expectedParamClass)
        val fromJsonMethod = adapter.javaClass.getMethod("fromJson", String::class.java)
        val requestInstance = fromJsonMethod.invoke(adapter, requestJson)
          ?: throw Exception("Failed to parse request from JSON for class ${expectedParamClass.name}")

        // Invoke the route method
        val result = routeMethod.invoke(instance, requestInstance)
          ?: throw Exception("Route calculation returned null")

        // Serialize the response object back to a JSON string
        val responseAdapter = adapterMethod.invoke(moshi, result.javaClass)
        val toJsonMethod = responseAdapter.javaClass.getMethod("toJson", Object::class.java)
        toJsonMethod.invoke(responseAdapter, result) as String
      } catch (e: Throwable) {
        var cause: Throwable? = e
        while (cause is java.lang.reflect.InvocationTargetException) {
          cause = cause.targetException
        }
        throw Exception("Routing calculation failed: ${cause?.message ?: e.message}")
      }
      routeResponse
    }
  }
}