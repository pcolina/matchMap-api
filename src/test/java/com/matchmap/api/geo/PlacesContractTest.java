package com.matchmap.api.geo;

import static org.assertj.core.api.Assertions.assertThat;

import graphql.language.AstPrinter;
import graphql.language.FieldDefinition;
import graphql.language.InputObjectTypeDefinition;
import graphql.language.InputValueDefinition;
import graphql.language.ObjectTypeDefinition;
import graphql.language.ObjectTypeExtensionDefinition;
import graphql.language.TypeDefinition;
import graphql.schema.idl.SchemaParser;
import graphql.schema.idl.TypeDefinitionRegistry;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class PlacesContractTest {

  private static final Path CONTRACT_DIRECTORY = Path.of("contracts/graphql");

  @Test
  void mutationSetsAListOfCityPins() throws IOException {
    Map<String, FieldDefinition> mutations = fieldsOf(loadContract(), "Mutation");

    assertThat(mutations).containsKey("setCityPins");
    FieldDefinition setCityPins = mutations.get("setCityPins");
    assertThat(setCityPins.getInputValueDefinitions())
        .extracting(InputValueDefinition::getName)
        .containsExactly("pins");
    assertThat(AstPrinter.printAst(setCityPins.getInputValueDefinitions().getFirst().getType()))
        .isEqualTo("[CityPinInput!]!");
    assertThat(AstPrinter.printAst(setCityPins.getType())).isEqualTo("[CityPin!]!");
  }

  @Test
  void singleCityMutationIsRemoved() throws IOException {
    assertThat(fieldsOf(loadContract(), "Mutation")).doesNotContainKey("setCityPin");
  }

  @Test
  void cityPinInputCarriesStatusAndDates() throws IOException {
    TypeDefinitionRegistry contract = loadContract();
    TypeDefinition<?> definition = contract.types().get("CityPinInput");

    assertThat(definition).isInstanceOf(InputObjectTypeDefinition.class);
    Map<String, String> fields = new TreeMap<>();
    for (InputValueDefinition field :
        ((InputObjectTypeDefinition) definition).getInputValueDefinitions()) {
      fields.put(field.getName(), AstPrinter.printAst(field.getType()));
    }
    assertThat(fields)
        .containsExactlyInAnyOrderEntriesOf(
            Map.of(
                "cityId", "ID!",
                "status", "PinStatus!",
                "startDate", "String",
                "endDate", "String"));
  }

  @Test
  void cityPinExposesDates() throws IOException {
    Map<String, FieldDefinition> cityPin = fieldsOf(loadContract(), "CityPin");

    assertThat(cityPin).containsKeys("city", "status", "startDate", "endDate");
    assertThat(AstPrinter.printAst(cityPin.get("startDate").getType())).isEqualTo("String");
    assertThat(AstPrinter.printAst(cityPin.get("endDate").getType())).isEqualTo("String");
  }

  private TypeDefinitionRegistry loadContract() throws IOException {
    TypeDefinitionRegistry registry = new TypeDefinitionRegistry();
    try (Stream<Path> files = Files.list(CONTRACT_DIRECTORY)) {
      for (Path file : files.filter(path -> path.toString().endsWith(".graphqls")).toList()) {
        registry.merge(new SchemaParser().parse(file.toFile()));
      }
    }
    return registry;
  }

  private Map<String, FieldDefinition> fieldsOf(TypeDefinitionRegistry contract, String name) {
    Map<String, FieldDefinition> fields = new TreeMap<>();
    TypeDefinition<?> definition = contract.types().get(name);
    if (definition instanceof ObjectTypeDefinition object) {
      addAll(fields, object.getFieldDefinitions());
    }
    for (ObjectTypeExtensionDefinition extension :
        contract.objectTypeExtensions().getOrDefault(name, List.of())) {
      addAll(fields, extension.getFieldDefinitions());
    }
    return fields;
  }

  private void addAll(Map<String, FieldDefinition> fields, List<FieldDefinition> definitions) {
    for (FieldDefinition field : definitions) {
      fields.put(field.getName(), field);
    }
  }
}
