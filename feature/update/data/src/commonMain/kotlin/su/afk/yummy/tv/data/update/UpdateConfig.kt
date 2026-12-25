package su.afk.yummy.tv.data.update

/**
 * Репозиторий, из релизов которого приложение забирает обновления. Владелец берётся из свойства
 * `yummytv.updateOwner`: сборка форка обновляется из своих релизов.
 */
internal object UpdateConfig {
    const val ORIGIN = "https://github.com"
    const val GITHUB_OWNER = UpdateBuildConfig.GITHUB_OWNER
    const val GITHUB_REPO = "YummyTV"
}
