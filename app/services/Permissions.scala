package services

import com.gu.pandomainauth.model.AuthenticatedUser
import com.gu.permissions.{PermissionDefinition, PermissionsConfig, PermissionsProvider}
import config.AWS
import play.api.Configuration

class Permissions(hasPermission: (PermissionDefinition, String) => Boolean) {
  private val legacyApp = "atom-maker" // used for old permissions, shared with MAM. TODO should these be separated?
  private val app = "atom-workshop"

  private val deleteAtom = PermissionDefinition(name = "delete_atom", legacyApp)
  private val access = PermissionDefinition(name = "atom_workshop_access", app)

  private val permissionDefinitions = Map(
    "deleteAtom" -> deleteAtom,
    "access" -> access
  )

  def canAccess(authedUser: AuthenticatedUser): Boolean = {
    hasPermission(access, authedUser.user.email)
  }

  def canDeleteAtom(authedUser: AuthenticatedUser): Boolean = {
    hasPermission(deleteAtom, authedUser.user.email)
  }

  def getAll(email: String): Map[String, Boolean] = permissionDefinitions.transform(
    (_, permission) => hasPermission(permission, email)
  )
}

object Permissions {
  def fromGrants(config: Configuration): Permissions = {
    val grants = config.subKeys.map(name => name -> config.get[Seq[String]](name).toSet).toMap
    new Permissions((permission, email) => grants.get(permission.name).exists(_(email)))
  }

  def forStage(stage: String): Permissions = {
    val provider = PermissionsProvider(PermissionsConfig(stage, AWS.region.id(), AWS.credentials))
    new Permissions((permission, email) => provider.hasPermission(permission, email))
  }
}
