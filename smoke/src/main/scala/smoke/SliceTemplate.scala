package smoke

import org.yaml.snakeyaml.Yaml
import org.yaml.snakeyaml.DumperOptions.FlowStyle
import org.yaml.snakeyaml.nodes.{
  MappingNode,
  Node,
  NodeTuple,
  ScalarNode,
  SequenceNode,
  Tag
}

import java.io.{Reader, StringWriter}
import java.nio.file.{Files, Path}
import scala.collection.mutable
import scala.jdk.CollectionConverters._
import scala.util.Using

private[smoke] object SliceTemplate {
  private val selection = Vector(
    "Parameters" -> Vector("Stage"),
    "Resources" -> Vector(
      WorkshopTables.preview.logicalId,
      WorkshopTables.live.logicalId
    )
  )

  def apply(source: Path): String =
    Using.resource(Files.newBufferedReader(source))(slice(_, source.toString))

  def slice(template: Reader, source: String): String = {
    val yaml = new Yaml()
    val root = entries(yaml.compose(template), source)
    require(!root.contains("Transform"), s"$source: unexpanded Transform")

    val seen = mutable.Set.empty[Node]
    def rejectTransforms(node: Node, location: String): Unit = if (
      seen.add(node)
    ) {
      require(
        node.getTag.getValue != "!Transform",
        s"$location: unexpanded !Transform"
      )
      node match {
        case mapping: MappingNode =>
          mapping.getValue.asScala.foreach { entry =>
            entry.getKeyNode match {
              case key: ScalarNode =>
                require(
                  key.getValue != "Fn::Transform",
                  s"$location: unexpanded Fn::Transform"
                )
              case _ =>
            }
            rejectTransforms(entry.getValueNode, location)
          }
        case sequence: SequenceNode =>
          sequence.getValue.asScala.foreach(rejectTransforms(_, location))
        case _ =>
      }
    }

    val sections = selection.map { case (section, names) =>
      val original = root.getOrElse(
        section,
        throw new IllegalArgumentException(s"$source: missing $section")
      )
      val available = entries(original.getValueNode, s"$source: $section")
      val kept = names.map { name =>
        val location = s"$source: $section.$name"
        val entry = available.getOrElse(
          name,
          throw new IllegalArgumentException(s"$source: missing $section.$name")
        )
        rejectTransforms(entry.getValueNode, location)
        entry
      }
      new NodeTuple(original.getKeyNode, mapping(kept))
    }

    // Reuse the nodes so CloudFormation gets the original types and intrinsic tags.
    val output = new StringWriter()
    yaml.serialize(
      mapping(root.get("AWSTemplateFormatVersion").toVector ++ sections),
      output
    )
    output.toString
  }

  private def entries(node: Node, location: String): Map[String, NodeTuple] =
    node match {
      case mapping: MappingNode if mapping.getTag == Tag.MAP =>
        val pairs = mapping.getValue.asScala.map { entry =>
          entry.getKeyNode match {
            case key: ScalarNode if key.getTag == Tag.STR =>
              key.getValue -> entry
            case _ =>
              throw new IllegalArgumentException(
                s"$location: expected string keys"
              )
          }
        }
        require(
          pairs.map(_._1).distinct.size == pairs.size,
          s"$location: duplicate keys"
        )
        pairs.toMap
      case _ =>
        throw new IllegalArgumentException(s"$location: expected a mapping")
    }

  private def mapping(nodes: Vector[NodeTuple]): MappingNode =
    new MappingNode(Tag.MAP, nodes.asJava, FlowStyle.BLOCK)
}
