package smoke

import org.scalatest.funsuite.AnyFunSuite

import java.io.StringReader

class SliceTemplateTest extends AnyFunSuite {
  private val template = """AWSTemplateFormatVersion: '2010-09-09'
                           |Parameters:
                           |  Stage: {Type: String}
                           |  UnrelatedParameter: {Type: String}
                           |Resources:
                           |  AtomWorkshopPreviewDynamoTable:
                           |    Type: AWS::DynamoDB::Table
                           |    Properties:
                           |      TableName: !Sub 'atom-workshop-preview-${Stage}'
                           |  AtomWorkshopLiveDynamoTable:
                           |    Type: AWS::DynamoDB::Table
                           |    Properties:
                           |      TableName: !Sub 'atom-workshop-live-${Stage}'
                           |  UnrelatedTable:
                           |    Type: AWS::DynamoDB::Table
                           |Outputs:
                           |  UnrelatedOutput: {Value: !Ref UnrelatedTable}
                           |""".stripMargin

  private def slice(source: String = template): String =
    SliceTemplate.slice(new StringReader(source), "source")

  test(
    "copies Stage and the two Workshop tables, preserving the naming intrinsics"
  ) {
    val result = slice()
    Seq(
      "AWSTemplateFormatVersion",
      "Stage:",
      "AtomWorkshopPreviewDynamoTable:",
      "AtomWorkshopLiveDynamoTable:"
    ).foreach(key => assert(result.contains(key)))
    Seq("preview", "live").foreach(kind =>
      assert(result.contains(s"!Sub 'atom-workshop-$kind-$${Stage}'"))
    )
    assert(!result.contains("Unrelated"))
    assert(!result.contains("Outputs"))
  }

  test("fails when a Workshop table is missing") {
    assert(
      intercept[IllegalArgumentException](
        slice(template.replace("AtomWorkshopLiveDynamoTable", "Other"))
      ).getMessage
        .contains("source: missing Resources.AtomWorkshopLiveDynamoTable")
    )
  }

  test("rejects unexpanded transforms") {
    Seq(
      "Transform: AWS::Serverless-2016-10-31\n" + template,
      template.replace(
        "!Sub 'atom-workshop-preview-${Stage}'",
        "!Transform {Name: Macro}"
      ),
      template.replace(
        "!Sub 'atom-workshop-preview-${Stage}'",
        "{Fn::Transform: {Name: Macro}}"
      )
    ).foreach { bad =>
      assert(
        intercept[IllegalArgumentException](slice(source = bad)).getMessage
          .contains("unexpanded")
      )
    }
  }
}
