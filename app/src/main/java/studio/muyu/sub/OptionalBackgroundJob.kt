package studio.muyu.sub

/** Registration is optional: a device policy or unavailable system service must not prevent launch. */
internal fun optionalBackgroundJob(register:()->Boolean):Boolean = try { register() } catch (_:RuntimeException) { false }
