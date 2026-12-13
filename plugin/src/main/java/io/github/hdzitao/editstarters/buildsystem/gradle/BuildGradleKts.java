package io.github.hdzitao.editstarters.buildsystem.gradle;

import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiElement;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.util.containers.ContainerUtil;
import io.github.hdzitao.editstarters.buildsystem.DependencyElement;
import io.github.hdzitao.editstarters.dependency.Bom;
import io.github.hdzitao.editstarters.dependency.Dependency;
import io.github.hdzitao.editstarters.dependency.Repository;
import io.github.hdzitao.editstarters.springboot.Starter;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.kotlin.psi.*;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * build.gradle.kts
 * 参考 https://github.com/JetBrains/kotlin/blob/master/idea/idea-gradle/src/org/jetbrains/kotlin/idea/configuration/KotlinBuildScriptManipulator.kt
 *
 * @version 3.2.0
 */
class BuildGradleKts extends AbstractBuildGradle<KtBlockExpression> {
    private final KtFile buildFile;
    private final KtPsiFactory factory;

    public BuildGradleKts(Project project, KtFile buildFile) {
        this.buildFile = buildFile;
        this.factory = new KtPsiFactory(project);
    }

    @Override
    public KtBlockExpression findOrCreateDependenciesTag() {
        return getOrCreateTopBlock(TAG_DEPENDENCY_MANAGEMENT);
    }

    @Override
    public KtBlockExpression findDependenciesTag() {
        return findTopBlock(TAG_DEPENDENCY_MANAGEMENT);
    }

    @Override
    public List<Dependency> findAllDependencies(KtBlockExpression dependenciesTag) {
        return PsiTreeUtil.getChildrenOfTypeAsList(dependenciesTag, KtCallExpression.class).stream()
                .map(this::getDependencyGroupArtifact)
                .collect(Collectors.toList());
    }

    @Override
    public void createDependencyTag(KtBlockExpression dependenciesTag, Starter starter) {
        List<Instruction> instructions = dependencyInstruction(starter);
        for (Instruction instruction : instructions) {
            addExpression(dependenciesTag, instruction.toInstString("${inst}(\"${point}\")"));
        }
    }

    @Override
    public KtBlockExpression findOrCreateBomsTag() {
        return getOrCreateBlock(getOrCreateTopBlock(TAG_BOM_MANAGEMENT), TAG_BOM_IMPORT);
    }

    @Override
    public List<Bom> findAllBoms(KtBlockExpression bomsTag) {
        return findAllCallExpression(bomsTag, TAG_BOM).stream()
                .map(tag -> newByGroupArtifact(getCallFirstParam(tag), Bom::new))
                .collect(Collectors.toList());
    }

    @Override
    public void createBomTag(KtBlockExpression bomsTag, Bom bom) {
        Instruction instruction = bomInstruction(bom);
        addExpression(bomsTag, instruction.toInstString("${inst}(\"${point}\")"));
    }

    @Override
    public KtBlockExpression findOrCreateRepositoriesTag() {
        return getOrCreateTopBlock(TAG_REPOSITORY_MANAGEMENT);
    }

    @Override
    public List<Repository> findAllRepositories(KtBlockExpression repositoriesTag) {
        return findAllCallExpression(repositoriesTag, TAG_REPOSITORY).stream()
                .map(tag -> {
                    List<KtValueArgument> arguments = tag.getValueArguments();
                    KtValueArgument first = ContainerUtil.getFirstItem(arguments);
                    if (first == null) {
                        return EMPTY;
                    }

                    if (first instanceof KtLambdaArgument) {
                        KtBinaryExpression urlStatement = findCallLambdaStatement((KtLambdaArgument) first, "url");
                        KtExpression right;
                        if (urlStatement == null || (right = urlStatement.getRight()) == null) {
                            return EMPTY;
                        }
                        if (!(right instanceof KtCallExpression)) {
                            return EMPTY;
                        }

                        return getCallFirstParam((KtCallExpression) right);
                    } else {
                        return getCallFirstParam(tag);
                    }
                })
                .map(Repository::new)
                .collect(Collectors.toList());
    }

    @Override
    public void createRepositoryTag(KtBlockExpression repositoriesTag, Repository repository) {
        Instruction instruction = repositoryInstruction(repository);
        addExpression(repositoriesTag, instruction.toInstString("${inst} { url = uri(\"${point}\") }"));
    }

    /**
     * 获取或创建顶层闭包
     */
    private KtBlockExpression getOrCreateTopBlock(String name) {
        KtScriptInitializer initializer = findTopLevelInitializer(name);

        KtCallExpression expression;
        if (initializer == null) {
            expression = (KtCallExpression) addExpression(buildFile, name + " {\n}");
        } else {
            expression = PsiTreeUtil.findChildOfType(initializer, KtCallExpression.class);
        }

        return requireLambdaBody(expression, name);
    }

    /**
     * 查找顶层闭包（不存在时返回 null，不创建）
     */
    private KtBlockExpression findTopBlock(String name) {
        KtScriptInitializer initializer = findTopLevelInitializer(name);
        if (initializer == null) {
            return null;
        }

        KtCallExpression expression = PsiTreeUtil.findChildOfType(initializer, KtCallExpression.class);
        return getLambdaBodyExpression(expression);
    }

    /**
     * 只查找脚本顶层的 initializer，避免命中 buildscript { repositories { ... } } 里的嵌套块
     */
    private KtScriptInitializer findTopLevelInitializer(String name) {
        KtScript script = buildFile.getScript();
        if (script == null) {
            return null;
        }

        Pattern regex = callNameRegex(name);
        for (KtDeclaration declaration : script.getDeclarations()) {
            if (declaration instanceof KtScriptInitializer) {
                KtScriptInitializer initializer = (KtScriptInitializer) declaration;
                if (regex.matcher(initializer.getText()).find()) {
                    return initializer;
                }
            }
        }
        return null;
    }

    /**
     * 获取或创建闭包
     */
    private KtBlockExpression getOrCreateBlock(PsiElement psiElement, String name) {
        KtCallExpression block = findCallExpression(psiElement, name);
        if (block == null) {
            block = (KtCallExpression) addExpression(psiElement, name + " {\n}");
        }

        return requireLambdaBody(block, name);
    }

    /**
     * 获取lambda体
     */
    private static KtBlockExpression getLambdaBodyExpression(KtCallExpression block) {
        if (block == null) {
            return null;
        }

        KtLambdaArgument ktLambdaArgument = ContainerUtil.getFirstItem(block.getLambdaArguments());
        if (ktLambdaArgument == null) {
            return null;
        }

        KtExpression argumentExpression = ktLambdaArgument.getArgumentExpression();
        if (!(argumentExpression instanceof KtLambdaExpression)) {
            return null;
        }

        return ((KtLambdaExpression) argumentExpression).getBodyExpression();
    }

    private static KtBlockExpression requireLambdaBody(KtCallExpression block, String name) {
        KtBlockExpression body = getLambdaBodyExpression(block);
        if (body == null) {
            throw new IllegalStateException("Invalid " + name + " block in build.gradle.kts");
        }
        return body;
    }

    /**
     * 查找语句
     */
    private KtCallExpression findCallExpression(PsiElement psiElement, String name) {
        Pattern pattern = callNameRegex(name);
        List<KtCallExpression> blocks = PsiTreeUtil.getChildrenOfTypeAsList(psiElement, KtCallExpression.class);
        return ContainerUtil.find(blocks, expression -> pattern.matcher(expression.getText()).find());
    }

    /**
     * 查找语句/批量
     */
    private List<KtCallExpression> findAllCallExpression(PsiElement psiElement, String name) {
        Pattern pattern = callNameRegex(name);
        List<KtCallExpression> blocks = PsiTreeUtil.getChildrenOfTypeAsList(psiElement, KtCallExpression.class);
        return ContainerUtil.findAll(blocks, expression -> pattern.matcher(expression.getText()).find());
    }

    private Pattern callNameRegex(String s) {
        return Pattern.compile("^" + s + "\\W");
    }

    /**
     * 第一参数
     */
    private String getCallFirstParam(KtCallExpression ktCallExpression) {
        List<KtValueArgument> valueArguments = ktCallExpression.getValueArguments();
        if (ContainerUtil.isEmpty(valueArguments)) {
            return EMPTY;
        }

        return trimQuotation(valueArguments.get(0));
    }

    /**
     * 获取依赖
     */
    private DependencyElement<KtCallExpression> getDependencyGroupArtifact(KtCallExpression ktCallExpression) {
        Map<String, String> namedArguments = ktCallExpression.getValueArguments().stream()
                .filter(argument -> argument.getArgumentName() != null)
                .collect(Collectors.toMap(
                        argument -> trimQuotation(argument.getArgumentName()),
                        argument -> trimQuotation(argument.getArgumentExpression()),
                        (first, second) -> first
                ));

        if (namedArguments.isEmpty()) {
            return newByGroupArtifact(getCallFirstParam(ktCallExpression), (groupId, artifactId) ->
                    new DependencyElement<>(groupId, artifactId, ktCallExpression));
        } else {
            String group = checkEmpty(namedArguments.get("group"));
            String name = checkEmpty(namedArguments.get("name"));
            return new DependencyElement<>(group, name, ktCallExpression);
        }
    }

    /**
     * 删除首尾引号
     */
    private String trimQuotation(String s) {
        return trimText(s, '"');
    }

    /**
     * 删除首尾引号
     */
    private String trimQuotation(PsiElement psiElement) {
        if (psiElement == null) {
            return EMPTY;
        }

        return trimQuotation(psiElement.getText());
    }

    /**
     * 添加语句
     */
    private PsiElement addExpression(PsiElement psiElement, String text) {
        PsiElement addEle = psiElement.add(factory.createExpression(text));

        if (addEle.getPrevSibling() != null
                && StringUtils.isNoneBlank(addEle.getPrevSibling().getText())) {
            addEle.getParent().addBefore(factory.createNewLine(1), addEle);
        }

        if (addEle.getNextSibling() != null
                && StringUtils.isNoneBlank(addEle.getNextSibling().getText())) {
            addEle.getParent().addAfter(factory.createNewLine(1), addEle);
        }

        return addEle;
    }

    private KtBinaryExpression findCallLambdaStatement(KtLambdaArgument first, String leftName) {
        List<KtExpression> statements = Optional.of(first)
                .map(KtLambdaArgument::getLambdaExpression)
                .map(KtLambdaExpression::getBodyExpression)
                .map(KtBlockExpression::getStatements)
                .orElse(null);
        if (ContainerUtil.isEmpty(statements)) {
            return null;
        }

        return (KtBinaryExpression) ContainerUtil.find(statements, statement -> {
            if (statement instanceof KtBinaryExpression) {
                KtExpression left = ((KtBinaryExpression) statement).getLeft();
                if (left != null) {
                    return Objects.equals(leftName, left.getText());
                }
            }

            return false;
        });
    }
}