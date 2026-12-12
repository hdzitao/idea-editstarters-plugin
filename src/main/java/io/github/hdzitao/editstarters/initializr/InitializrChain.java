package io.github.hdzitao.editstarters.initializr;

/**
 * Initializr处理链
 *
 * @version 3.2.0
 */
public class InitializrChain {
    private final Initializr[] chain;

    private int i = 0;

    public InitializrChain(Initializr... chain) {
        this.chain = chain;
    }

    public void initialize(InitializrRequest request, InitializrResponse response) throws Exception {
        if (i >= chain.length) {
            // 责任链结束，没有处理者
            return;
        }
        chain[i++].initialize(request, response, this);
    }
}
