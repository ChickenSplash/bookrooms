// Made by tools/models.py from assets/bookrooms/entity_models, textures/entity and the design pages' movement: don't edit.
window.MODELS = {"archivist":{"texture":"archivist","size":[128,64],"parts":[{"name":"all","pivot":[0,24,0],"boxes":[],"children":[{"name":"leg_l","pivot":[-2,-30,0],"boxes":[{"uv":[114,0],"from":[-1,0,-1],"size":[2,30,2]}],"children":[]},{"name":"leg_r","pivot":[2,-30,0],"boxes":[{"uv":[114,0],"from":[-1,0,-1],"size":[2,30,2]}],"children":[]},{"name":"robe","pivot":[0,-30,0],"boxes":[{"uv":[84,0],"from":[-4.5,-1,-3],"size":[9,10,6]},{"uv":[46,0],"from":[-5,7,-4.5],"size":[10,9,9]},{"uv":[0,0],"from":[-5.5,14,-6],"size":[11,9,12]}],"children":[]},{"name":"torso","pivot":[0,-30,0],"boxes":[{"uv":[0,21],"from":[-4,-12,-2],"size":[8,12,4]},{"uv":[24,21],"from":[-4.5,-12.5,-2.5],"size":[9,3,5]}],"children":[{"name":"head","pivot":[0,-12.5,0],"boxes":[{"uv":[64,21],"from":[-3,-9.5,-1],"size":[6,9,2]},{"uv":[80,21],"from":[-4,-10,1],"size":[8,10,1]},{"uv":[98,32],"from":[3,-10,-1],"size":[1,10,2]}],"children":[{"name":"cover","pivot":[4,0,-1],"boxes":[{"uv":[80,32],"from":[-8,-10,-1],"size":[8,10,1]}],"children":[]}]},{"name":"arm_l","pivot":[-5,-11,0],"boxes":[{"uv":[114,0],"from":[-1,0,-1],"size":[2,30,2]},{"uv":[52,21],"from":[-1.5,-1,-1.5],"size":[3,15,3]}],"children":[]},{"name":"arm_r","pivot":[5,-11,0],"boxes":[{"uv":[114,0],"from":[-1,0,-1],"size":[2,30,2]},{"uv":[52,21],"from":[-1.5,-1,-1.5],"size":[3,15,3]}],"children":[]}]}]}],"image":"data:image/png;base64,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","egg":"data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAABAAAAAQCAYAAAAf8/9hAAACkUlEQVR4nHVT30tUQRT+Zu7sj1xZaIMlDKKCCvJFKN/CfkAKSplQuokmldSG/aBHBSkI+g+CQi1dItFEsqiXZYMIHwqkILXUNLBWzWzL1dXdu/fOiZlNTdrOw72cOd855zvfnGH4jwVPF5NtSXDOYEuJ1ocRlg0nsh2eO3WYyksKQZIgieB2OUAEauvMXmSd3Wi6SDPjL+hXtJ9ik6/o62iY5qP9NDUWoeuNQVrBleXn0T8Myo/sJS9fgGXZCLXchWlaeoRA3Vl0he7DXljQmL7wANvm8+DgTj+tK1CwrxDXmq8CDoHLTY0AAXPTs2CMobb+PN4PjYF5XqMvPKDx/lz3GoObzZfoSrAaUFOaJuByATDgcAik0xaklHA6BUpLihCd/k6JkXdoqM9fK2CaaSSWllGUH9C+6vp25CWICAcOVeu/adloa7kFg3NIALdbh8AVWInTcCGguynr9Ts1ffVJJJZ1sTubHJocEVATKIOxuwDR+aUMAykJDmFACIHnz+5BCAMRITD1aRw5ORsQCYcUJXRMfIEwDCwtJ8E5R1rtyZ7tW3SvVCqNZDKluxkG15T1uWnCrfRQPqm9kHC7nTr+ZjLGxPDnKDvJGT160KGvTyVX1tahK9QOYXCYaRtngkF9jd/m4lrMkqPHMfphOKPVrq2bqbqmAqXF+3UBtbaqmdo+RdXtdmm6KqboJ1MpnRjqfIrW9l4mRidnGGOM+nq6YVkSQnAcO1GJx91dem6VWFFVhSc93eDKt6X2Pw4OZhjsyPPTxNQs2+j1kM+bq5XWwhLpBDWr0mV1hwH8jC8iFk9o6LrH4fN6tHY+rydzwDLhFdCP+CIYGGLxxdW8rK/L581Vkv8Jk9ZEsfg7ccV+A+vgLmV5mI8TAAAAAElFTkSuQmCC"},"book":{"texture":"book","size":[64,32],"parts":[{"name":"book","pivot":[0,20,0],"boxes":[{"uv":[32,0],"from":[-5,-1.5,0],"size":[10,3,0.5]}],"children":[{"name":"upper","pivot":[0,-1,0],"boxes":[{"uv":[0,0],"from":[-5,-0.5,-6],"size":[10,0.5,6]},{"uv":[0,8],"from":[-4,0,-5.5],"size":[8,1,5]}],"children":[{"name":"leaf_upper","pivot":[0,1,-0.5],"boxes":[{"uv":[26,8],"from":[-4,0,-5],"size":[8,0,5],"faces":["down"]}],"children":[]}]},{"name":"lower","pivot":[0,1,0],"boxes":[{"uv":[0,0],"from":[-5,0,-6],"size":[10,0.5,6]},{"uv":[0,16],"from":[-4,-1,-5.5],"size":[8,1,5]},{"uv":[40,24],"from":[-4,-1.01,-2.5],"size":[11,0,1],"faces":["down"]}],"children":[{"name":"leaf_lower","pivot":[0,-1,-0.5],"boxes":[{"uv":[26,16],"from":[-4,0,-5],"size":[8,0,5],"faces":["down"]}],"children":[]}]}]}],"image":"data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAEAAAAAgCAYAAACinX6EAAAFSklEQVR4nO1YW48URRT+uqr6PjPrYqIkEuQdiFGXheWWQPRRfwA/jj/go0ZQghEXlAW8oIjhQRMlGlDCZXd6+lLV3eY7Pbv6MA+zD8u89Ekm01OX853znUvVtHfh3UOt8oBQa+SuhgdAeR4KVyPQSp618jAuLbRSqJsGw9BH07YYlw7LSYAWgK0btC1kX920SPxOH/dTp2taRL4GF4dGoaobaM/DxNbym1hc2DQtjFaimxg+MdsWbduKHUYpGSdG7GsZo47S1YL/Suzj4sZvhJxLzLbDNJZKh6HpJpQnQKVrUDqCK7ip83SSzgRGifPbZHDP/+dpOB1NfINEechtLTq4Pg2N4NEx7rNNA1d3JD2bVGIT9Re2xlLkI6scbN2icg5JYNB6HanECLUSMhgE2rEbUXSQIJXrjKPSF4UVgwhIACqnsalvBICkZRIhCZpE1dcKg5DzVpyqp9HjPCM8qWgYCfYFmHq2SisOM4KTqoZS3k6k+WmmASGJodGin6RwrtvnBIOEvsit2M51uyIA6DaRcUaKqURnOOaxNKaAfGYER5G/A0JgksS9fPY8T4xkmpZ0yjpJS2YJJTIauXVCKFOe66iLGZAEGpFRooMYxKSzxOS8ZGTTyr6OTGA5DsQuBoe4nKftuxFDQPYARozOE5RKKtdlwyAwEimCcJzZUtZdbdOoum2QFQ2MZvS6cvK8ro5ZNnTg+aQSEvg7MpBIZ4VFGhhc3Ph17nrdCzHSfABJJbL4LK8kZDSWBpIERoxEsWmxFjnO6HEhHeQ+kljVbKKelFI3zxWtrCexzBIKI8hSIOmLFrUdNWlC0pQgztIJ1jNdkGbDgp86xPolEdvjfGY3oJ6uOxtpSExPkra9juQwtSkkw9XNgt3vBTPr74+fP27zvIRzDkHgQykFozWscyiKEgcOHkJZVQiDAHdufYtjx1eQZTn27RuB+5YPnJyrru2L+y2zjYuvfHYFq2triKIA1jpEUYhw+cie9wc1a5BHEZ0dDBL5dq4WqqrKChl1XeOXe/f/U+J5uPv9DyiKSjrxvJJlE1z65BJcXePY2gmMRgNc/fyqzAnmSxA1a5ARGKSx9II4ipAmkYyNhqmQkyYxjq+twlr2CCCb5PCNgc8LTxzODe4pBW20ZM/X69exuTmWyLMP5UWBhRLgXI1JXkgjq6zbaVw0MC9KrF+7IdFm+i8tDXHkraNCzrPnm3ODp3GEKAgk8idOnZLjkRkmhk2/91q8WYMP7nwktUln+T0eT5CmsRjFHjBcenWaHaH0Aqph9EnYIE0w3L86V+1uPvquJdFN0wgWpbIWLe8cvsFo/zt73gO8vx5cbh///RSvv7YPe/n99pkLC73w9NLLbPFmDW492pCzTGuNL7/4CqfPnJRuzXplo3v65PHOScH3A3Js2u6OMBykePPoh3Ol+5OHG61WGsZoXL+2jvPvn5d+sDWeyKmy/MbKYu4BWmvcunlbmt/K6op0/41vNpDnBcIwkDVJEslpwCNsnOXSvNgkOTav8HLF44/7Tp09IyTeuMbfnpCy0GOwljc8Le79+JPcBququxjxrJajsbLyke7NNzZ8k2M09C7+jpJMricBt2/elOife+8cAt9HksR4GaJmDfI4O332pBBQlpVEntFiZtBo3gvoPB3mGvlDJed290JjXjGme/skOFUlOi59elnGtrYyLLQHTPICURiK45vjTM589oA4DvHnw98Rx7wdWrn7MzN4DeZ/h+EwxcHDH8xVu9k/d1s6z32DQSqZx/Rnlo1GQ4TLh/t7QC+99NJLL7300ksvvWBP5F+E3nFBUtsfRQAAAABJRU5ErkJggg==","egg":"data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAABAAAAAQCAYAAAAf8/9hAAACLklEQVR4nKVTW2gTQRQ9s5uGJK1aSy1aH1BBf6wfWohEfCASIwTb2BUJRQURUcQPEUF/KqgfCvoh+FWwgaAFtRqjFvohpUorVokKUWlTQgw+ojURa2m3G7M7V3Yi0ZBUEQ8MzNyZe+65M2eA/wSbaWNtQy1lJnNiXjfLisFEuuxZS7nguqXzaPWiuRj+NCXWy+ocIBA9SmRmLFjAyRMHaSzRT6l4H7mXLxQjnXwoYu3HDxD+pMDVUEunzh7Lh7Up2Cwy1Jwu9mRZxpbNLjAGOn2uo6BE+p1AYkDwwnkgqwI2IRuMMWhaFrquoyd0C/19D8orONN+mA7t34maxfUANwDokBgDJ4LDboOW/Y5tyg60+i3o6OymwJUwKyJ4/mQI2m4frl26CN0wsOvIUXDKP9O0lkX31SDSXyaEIs7LKGhc1QSrtQLrPS2orLTjfewNND3ff1WVA2179yGeeAciwuVgqJTg5YsIugKqqAAQlLY9MDhBliQQJ3QFOuHc6EZvOIT4yEgpQdMaF5wbnKIC54Tk2xSmcwaIdERfj8K1yYOcrsPbqmBsMozBSKyYIDL0GBOfk1D8fty7cR3e7YogM2Gq6rl9EwxM3E9sePTXy+En7tx/xnrvDoAbHFubfSLZTDSH2Ybb2wJPsw8ZtQIDT2MFH5RYc2V9Na2YPxsWSUI8bd4JsKTGBlliiH4Yx6uP34pyynq7ccEcMj3wVc3BbKLabhGeiKbG//4X/hU/AJpP4iyU3HUvAAAAAElFTkSuQmCC","armor":{"texture":"book_armor","size":[64,64],"parts":[{"name":"book","pivot":[0,20,0],"boxes":[{"uv":[0,0],"from":[-5.25,-1.52,0.02],"size":[10.5,3.04,0.73]},{"uv":[24,0],"from":[-4,-1,0.65],"size":[2,2,0.35]},{"uv":[30,0],"from":[2,-1,0.65],"size":[2,2,0.35]}],"children":[{"name":"upper","pivot":[0,-1,0],"boxes":[{"uv":[0,5],"from":[-5.25,-0.75,-6.25],"size":[10.5,0.73,5.7]},{"uv":[34,5],"from":[-1,-1,-5.75],"size":[2,0.35,4.7]},{"uv":[49,5],"from":[-5.5,-1,-6.5],"size":[3,0.9,3]},{"uv":[0,13],"from":[2.5,-1,-6.5],"size":[3,0.9,3]}],"children":[{"name":"leaf_upper","pivot":[0,1,-0.5],"boxes":[],"children":[]}]},{"name":"lower","pivot":[0,1,0],"boxes":[{"uv":[13,13],"from":[-5.25,0.02,-6.25],"size":[10.5,0.73,5.7]},{"uv":[47,13],"from":[-1,0.65,-5.75],"size":[2,0.35,4.7]},{"uv":[0,21],"from":[-5.5,0.1,-6.5],"size":[3,0.9,3]},{"uv":[13,21],"from":[2.5,0.1,-6.5],"size":[3,0.9,3]}],"children":[{"name":"leaf_lower","pivot":[0,-1,-0.5],"boxes":[],"children":[]}]}]}],"images":{"copper":"data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAQAAAAEACAYAAABccqhmAAAEJElEQVR4nO3dMW/TQBQA4Ab5LzC0EisTC78ACYmpUyXEiLLxJyoGlBUxMbB17tIpE3tWpKpTOyEGhBgQzJXKBCKXxo5xz/b5fd9mcjXnmjze+c7vZl+PX9zskd3+4nS27bPrD2863YPq1eut5+7j/JTr3tAdiK7rl/PPObadJ/f5KZsAAIFVdR/ef/Co9oe/f7kYpH3650P0oX3709qfgyHIACCw2gyA/p0sz4o+P2WRAUBg1fL86u/B/PBo7cO6sfZturb/8fNXbfvl+eb/XiX2GcZCBgCBeQYw9A3IvMjGIh7qyAAgsNoM4N/nA6Uosc8wFBkABCYAQGACAAAAAAAATFXWZahpvcGxFusYrkhIu/alL+udYm3C68yl0nJfs2lACEwAgMAEAAgs6+vA6Vj35bv3a8dvnz/ptVjH4uOnteOnD69uLSoy1n5OTVqeLL0PJZYvu7xYrR2vPn+rvcam9rnJACAwAQACEwAgsF5LgjWNpdtqKsiZOn72eKfxVin9ZHxWLe/V0PdWBgCBCQAQmAAAgWV9BtB2frzr2Hnq/WT8a/vnyTx/1/bzw6ObnO8OyAAgMAEAAhMAILBB3wVI57tz21xjf1BUP8mvGmHNgZxkABCYAACB2R2YwUpe7TAFlh7fWV+ipfqjCADpWLbvddC7jqVL6WcffFGmzRAAAhMAILBZWrqbmPYXp8bEAckAIDABAAAAAAAAACZnFm0/9C7SRVNpHYGmWoN9tR/q723bfsz3uo/vwhiu3zoACEwAgMAEAAisirYfehdNtQOb9hRsu/9A2j7df2CzduDVrb/zsfZzak6WZ2vH6X1IPx8DGQAEJgBAYAIABFZF2w/9LjWNpXPvMZjuV7Dtd1tKP+mfDAACEwAgMAEAAqui7YfeRdv58a5j56n3k+HJACAwAQACEwAgsGoM7yRP5V2AdL47t8019gdF9ZPhyQAgMAEAAut1e3AYWs6SdvPmKe70+M768r9DeQGgg3Qs2/ca913H0qX0sw+eea0zBIDABAAIbHJTgGnpbmLaX5xO7t92DjIACEwAAAAAAAAAgMmZjelliiHWak/teqAN6wAgMAEAAhMAILDO9QAuL1a175qnRRCa2g9tatcDdWQAEJgAAIEJABBY52cAbce8Yx8jT+16oI4MAAITACAwAQACm+VeC59butZ+atcDOckAIDABAAITAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAYK9svwHlV7iTkKqIrgAAAABJRU5ErkJggg==","diamond":"data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAQAAAAEACAYAAABccqhmAAAEKklEQVR4nO3dMU8UQRQAYM6cLRZY+A/4Fya2diYaCwsKO+1NqCgv8T9oQmlFd52hJ8FQGU1sTSy0kBILbcB4A7fLuszOzr7v65Yd9mZZ7uXN7uyb2cMfn39vkN1ya3u2bt/+r2+9rsHO7Xtrjz3E8anXrdIdiK7vl/PiGOuOk/v41E0AgMDmTTufbt5p/OV3pz+LtE9/XqIPXdsvG38LypABQGCNGQDD2z04rPr41EUGAIHNT95/+LuxePRgZWfTWPsqfdt//PSlsf3u19NLP6uxzzAWMgAIzD2AwnJPsjGJhyYyAAisMQP49/5ALWrsM5QiA4DABAAITAAAAAAAAICpyjoNNa03ONZiHaU+t2v72qf1TrE24X7mUmm5z9ljQAhMAIDABAAILOvrwOlY9+XjFyvb998uBi3W8f31m5Xtk2dPriwqMtZ+Tk1aniy9DjWWL9s7Ol7ZPksKwqTn2NY+NxkABCYAQGACAAQ2aEmwtrF0V20FOVN3Xz2/1nirln4yPmcdr1XpaysDgMAEAAhMAIDAst4D6Pp8vO/Yeer9ZPxz+xfJc/7e7Tv2p+u7AzIACEwAgMAEAAis6LsA6fPu3NI59pvnc+xr6Sf57Yyw5kBOMgAITACAwKwOTLGSV22PwC7tv8G+REv1RxEA0rHs0POgrzuWrqWfQ/BFmTZDAAhMAIDAZmnpbmJabm0bEwckA4DABAAAAAAAAACYnFm09dD7SCdNpXUE2moNDtW+1Od2bT/maz3Ed2EM528eAAQmAEBgAgAENo+2HnofbbUD29YU7Lr+QNo+XX8grR14cl5HIP2bj7WfU7N7cLiynV6HdP8YyAAgMAEAAhMAILB5tPXQb1LbWDr3GoPpegXr/ra19JPhyQAgMAEAAhMAILB5tPXQ++j6fLzv2Hnq/aQ8GQAEJgBAYAIABDYfwzvJU3kXIH3enVs6x/5iTcFa+kl5MgAITACAwAZdHhxKy1nSbtHyiPvS/hvsy/8O5QWAHtKx7NBz3K87lq6ln0Nwz2uVIQAEJgBAYJN7BJiW7iam5db25P63c5ABQGACAAAAAAAAAEzObEwvU5SYqz2184EuzAOAwAQACEwAgMB61wPYOzpufNc8LYLQ1r60qZ0PNJEBQGACAAQmAEBgve8BdB3zjn2MPLXzgSYyAAhMAIDABAAIbJZ7Lnxu6Vz7qZ0P5CQDgMAEAAhMAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAgI26/QHKcb8QZJVxCAAAAABJRU5ErkJggg==","golden":"data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAQAAAAEACAYAAABccqhmAAAEGklEQVR4nO3dsW7UMBgA4B69pWJC6lOwIdEJMSKGPkclJsTEzsoETKATU5+h020MLJxg7NYnQOrEWMoE4tw2aQiOY//ft4W4qdNwv36fnd+L71+eXO6Q3f7BenHTuYvLl6Oewe7i9Y3XnuL61OtO6Q5EN/bD+fsaN10n9/WpmwAAgS27Tt57+KDzh88334q0T/+9RB+Gt193/hyUIAOAwDozAKZ3crSq+vrURQYAgS0/f9j8OThcHW2d7BprX2ds+/PTr53t/+5rzX2GuZABQGC+Aygs9yIbi3joIgOAwJatjV9r7DOUIgOAwAQACEwAAAAAAACAVmVdhprWG5xrsY5yRUKGta99WW+LtQkvMpdKy33PpgEhMAEAAhMAILCsrwOnY93nj95tHb96+3jSYh1v3v/YOn56f3NtUZG59rM1aXmy9DnUWL7s7Pjj1vHpp5+d99jXPjcZAAQmAEBgAgAENmlJsL6x9FB9BTlTL57dvdV4q5Z+Mj+nA59V6WcrA4DABAAITACAwLJ+BzB0fnzs2Ln1fjL/tf2HyTz/2PYXq53LnO8OyAAgMAEAAhMAILCi7wKk8925XV1jv1dVP8lvd4Y1B3KSAUBgAgAEZndgipW86psCS88PnRLrEi3Vn0UASMeyU6+Dvu1YupZ+TsEHpW2GABCYAACBLdLS3cS0f7A2Jg5IBgCBCQAAAAAAAADQnEW0/dDHSBdNpXUE+moNTtW+1O8d2n7Oz3qKz8Ic7t86AAhMAIDABAAIbBltP/Qx+moH9u0pOHT/gbR9uv/A1dqBm2v/5nPtZ2tOjlZbx+lzSM/PgQwAAhMAIDABAAJbRtsP/X/qG0vn3mMw3a/gpr9tLf1kejIACEwAgMAEAAhsGW0/9DGGzo+PHTu33k/KkwFAYAIABCYAQGDLObyT3Mq7AOl8d25X19jvVdVPypMBQGACAAQ26fbgUFrOknaHPVPc6fmhU95d/nUoLwCMkI5lp17jftuxdC39nILvvLYZAkBgAgAE1twUYFq6m5j2D9bN/d/OQQYAgQkAAAAAAAAA0JzFnF6mKLFWu7X7gSGsA4DABAAITACAwEbXAzg7/tj5rnlaBKGvfWmt3Q90kQFAYAIABCYAQGCjvwMYOuad+xi5tfuBLjIACEwAgMAEAAhskXstfG7pWvvW7gdykgFAYAIABCYAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAADATt1+AYXMtmEMABlKAAAAAElFTkSuQmCC","iron":"data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAQAAAAEACAYAAABccqhmAAAD70lEQVR4nO3dwVHjMBQAULLjItIDPXBxQZTgSQlQB6fcU0NOHLmnC/a0OxsNseN1ZFn6791MhJFj8ucrkr92p9Pp+4ns+r7f3Xrtcrksugf7/f7mudc4P/X6VboD0S39cP45x63z5D4/dRMAILBu7MXn5+fRX/78/CzSPv15iT48qj2UJAOAwEYzANZ3OByqPj91kQFAYN3Hx8ffg2EYrl4cG2v/ZGn7r6+v0fb/9rXmPsNWyAAgMN8BFJZ7kY1FPIyRAUBgXWvj1xr7DKXIACAwAQACEwAAAAAAAKBVWZehpvUGaykwstV+1r6st8XahJfMpdJyX7NpQAhMAIDABAAILOvjwOlYt+/7q+P39/dVi3W8vb1dHb+8vPxYVGSr/WxNWp4svQ81li87Ho9Xx+fzefQap9rnJgOAwAQACEwAgMBWLQk2NZaea6ogZ+r19fWu8VYt/WR7zjPvVel7KwOAwAQACEwAgMCyfgcwd3586di59X6y/bX9QzLPv7T9MAzfOZ8dkAFAYAIABCYAQGBFnwVI57tzu7XGvpZ+kt9+gzUHcpIBQGACAARmd2CKlby6YwosPX5YX6Kl+psIAOlYdu110PeOpWvp5xp8UNpmCACBCQAQ2C4t3U1Mfd8bEwckA4DABAAAAAAAAABozi7afuhLpIum0joCU7UG12pf6u/Obb/le73GZ2EL128dAAQmAEBgAgAE1kXbD32JqdqBU3sKzt1/IG2f7j9wq3Zg+p5vtZ+tORwOV8fpfUhf3wIZAAQmAEBgAgAE1kXbD/2RpsbSufcYTPcruPXe1tJP1icDgMAEAAhMAIDAumj7oS8xd3586di59X5SngwAAhMAIDABAALrtvBMcivPAqTz3bndWmNfSz8pTwYAgQkAENiq24NDaTlL2g3TU9zp8cP68r9DeQFggXQsu/Ya93vH0rX0cw2+87pmCACBCQAQWHNTgGnpbmLq+765/+0cZAAQmAAAAAAAAAAAzdlt6WGKEmu1W7semMM6AAhMAIDABAAIbHE9gOPxOPqseVoEYap9aa1dD4yRAUBgAgAEJgBAYIu/A5g75t36GLm164ExMgAITACAwAQACGyXey18bula+9auB3KSAUBgAgAEJgAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAMBT3X4DUu2y7DSzAtYAAAAASUVORK5CYII=","leather":"data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAQAAAAEACAYAAABccqhmAAAEGklEQVR4nO3dMW7UQBQA0CzaE+QAQEWRhoIKKRJtDkAVJDrQHoCWlioHiCiRyAEoEF0SKRINTZoookCCCNEicYBQgdhJ1l7jjO2Z/15nPDjjOPv1Z2f8Z/bhxaPLDbLb2TuerTp39vppr2ew9fzNymsPcX3KdWvsDkTX98P55xqrrpP7+pRNAIDA5k0nb9+70/ifv33+Okr79N/H6MNNtYcxyQAgsMYMgOHtH5wUfX3KIgOAwObvP138PVjsbi+dbBprX6dv+y/ffza2/7evJfcZpkIGAIH5DmBkuRfZWMRDExkABDavbfxaYp9hLDIACEwAgMAEAAAAAAAAqFXWZahpvcFSCoxMtZ+lL+utsTbhWeZSabnv2TQgBCYAQGACAASW9XXgdKz77NW7peOXj+8PWqzj7cfl8w/uXlxbVGSq/axNWp4sfQ4lli87OjxdOj7/8avxHtva5yYDgMAEAAhMAIDABi0J1jaW7qqtIGfqycM7a423Sukn03Pe8VmN/WxlABCYAACBCQAQWNbvALrOj/cdO9feT6a/tn+RzPP3bb/Y3b7M+e6ADAACEwAgMAEAAhv1XYB0vju3q2vsN4vqJ/ltTbDmQE4yAAhMAIDA7A7MaCWv1pgCS49vrC/RUv1JBIB0LDv0Ouh1x9Kl9HMIPih1MwSAwAQACGyWlu4mpp29Y2PigGQAEJgAAAAAAAAAANWZRdsPvY900VRaR6Ct1uBQ7cf6uV3bT/lZD/FZmML9WwcAgQkAEJgAAIHNo+2H3kdb7cC2PQW77j+Qtk/3H7haO/Di2t/5VPtZm/2Dk6Xj9Dmk56dABgCBCQAQmAAAgc2j7Yd+k9rG0rn3GEz3K1j1uy2lnwxPBgCBCQAQmAAAgc2j7YfeR9f58b5j59r7yfhkABCYAACBCQAQ2HwK7yTX8i5AOt+d29U19ptF9ZPxyQAgMAEAAht0e3AYW86Sdov2Ke70+Mb68r9DeQGgh3QsO/Qa93XH0qX0cwi+81pmCACBCQAQWHVTgGnpbmLa2Tuu7m87BxkABCYAAAAAAAAAQHVmU3qZYoy12rXdD3RhHQAEJgBAYAIABNa7HsDR4Wnju+ZpEYS29mOr7X6giQwAAhMAIDABAALr/R1A1zHv1MfItd0PNJEBQGACAAQmAEBgs9xr4XNL19rXdj+QkwwAAhMAIDABAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAANsr2G+cItt9vbLoSAAAAAElFTkSuQmCC","netherite":"data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAQAAAAEACAYAAABccqhmAAAEDUlEQVR4nO3dMVIUQRQAUNbaG2AgBzAy8A6yiRGZGRfwAByCAxiarNFm5HAATSiKIjLTAKmivAJmltvFzjAOPT3d/71smGbp2WF//d7u+b04/nD8sEd26816sevcyceTUffg9NPpztee4vWp10IAKBsAxn44+z6ouV+fur0o3QGgnGXXyYOXB52/fHt/W6R9+vMSfXiu9lCSDAAC68wAmN75xVnVr09dZAAQ2PLm6tvfg9Xh0dbJrrH2Y8a2v//5o7P9v32tuc8wFzIACMx3AIXlnls3d08XGQAEtmxt/Fpjn6EUGQAEJgBAYAIAAAAAAAC0Kusy1LTcWC0FRubaz9qX9bZYm/DkGUuulbhm04AQmAAAgQkAEFjWx4HTse6Xzeet48N37yct1nH1/Wbr+NX+/qNFRebaz9ak5cnS+1Bj+bLry69bx3e/f3VeY1/73GQAEJgAAIEJABDYpCXB+sbSQ/UV5Ey9ff3mSeOtWvrJ/NwNvFel760MAAITACAwAQACy/odwND58bFj59b7yfzX9q+Sef6x7VeHew85nx2QAUBgAgAEJgBAYEWfBUjnu3Pbtca+ln6S3+kMaw7kJAOAwAQACMzuwBQredU/BXY0akqsS7RUfxYBIB3LTr0O+qlj6Vr6OQUflLYZAkBgAgAEtkhLdxPTerM2Jg5IBgCBCQAAAAAAAADQnEW0/dDHSBdNpXUE+moNTtW+1N8d2n7O93qKz8Icrt86AAhMAIDABAAIbBltP/Qx+moH9u0pOHT/gbR9uv/ArtqB6Xs+13625vzibOs4vQ/p+TmQAUBgAgAEJgBAYMto+6E/p76xdO49BtP9Cna9t7X0k+nJACAwAQACEwAgsGW0/dDHGDo/Pnbs3Ho/KU8GAIEJABCYAACBLefwTHIrzwKk89257VpjX0s/KU8GAIEJABDYpNuDQ2k5S9qteqe4j0ZNeXf536G8ADBCOpadeo37U8fStfRzCr7z2mYIAIEJABBYc1OAaeluYlpv1s39b+cgA4DABAAAAAAAAABozmJOD1OUWKvd2vXAENYBQGACAAQmAEBgo+sBXF9+7XzWPC2C0Ne+tNauB7rIACAwAQACEwAgsNHfAQwd8859jNza9UAXGQAEJgBAYAIABLbIvRY+t3StfWvXAznJACAwAQACEwAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAGCvbn8AByivwuMCdf8AAAAASUVORK5CYII="}}},"chainwarden":{"texture":"chainwarden","size":[128,128],"parts":[{"name":"all","pivot":[0,24,0],"boxes":[],"children":[{"name":"leg_r","pivot":[-5,-16,0],"boxes":[{"uv":[64,0],"from":[-3,0,-3],"size":[6,13,6]},{"uv":[0,72],"from":[-3.5,13,-4.5],"size":[7,3,8]}],"children":[]},{"name":"leg_l","pivot":[5,-16,0],"boxes":[{"uv":[64,0],"from":[-3,0,-3],"size":[6,13,6]},{"uv":[0,72],"from":[-3.5,13,-4.5],"size":[7,3,8]}],"children":[]},{"name":"body","pivot":[0,-16,0],"boxes":[],"children":[{"name":"lamp","pivot":[0,-6,0],"boxes":[{"uv":[28,58],"from":[-3,-7,-3],"size":[6,7,6]},{"uv":[104,72],"from":[-2,-9,-2],"size":[4,2,4]}],"children":[{"name":"loop","pivot":[0,0,0],"boxes":[{"uv":[36,83],"from":[-1.5,-11,0],"size":[3,2,0],"faces":["north"]},{"uv":[120,72],"from":[0,-11,-1.5],"size":[0,2,3],"faces":["west"]}],"children":[]},{"name":"links","pivot":[0,0,0],"boxes":[{"uv":[0,83],"from":[-1.5,-14,0],"size":[3,4,0],"faces":["north"]},{"uv":[30,72],"from":[0,-15,-1.5],"size":[0,6,3],"faces":["west"]}],"children":[]}]},{"name":"shell","pivot":[0,0,0],"boxes":[{"uv":[52,58],"from":[-7,-4,-4],"size":[14,4,8]},{"uv":[0,0],"from":[-10,-18,-6],"size":[20,14,12]},{"uv":[0,26],"from":[-11,-19,-7],"size":[22,2,14]},{"uv":[0,42],"from":[-11,-5,-7],"size":[22,2,14]}],"children":[]},{"name":"head","pivot":[0,-19,0],"boxes":[{"uv":[72,42],"from":[-4,-7,-4],"size":[8,7,8]},{"uv":[36,72],"from":[-3,-9,-3],"size":[6,2,6]},{"uv":[30,83],"from":[-1.5,-12,0],"size":[3,3,0],"faces":["north"]}],"children":[]},{"name":"arm_r","pivot":[-13,-15,0],"boxes":[],"children":[{"name":"pauldron_r","pivot":[0,0,0],"boxes":[{"uv":[96,58],"from":[-3,-3,-3],"size":[6,6,6]}],"children":[]},{"name":"chain_r","pivot":[0,3,0],"boxes":[],"children":[{"name":"seg_r0","pivot":[0,0,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r1","pivot":[0,4,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r2","pivot":[0,8,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r3","pivot":[0,12,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r4","pivot":[0,16,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r5","pivot":[0,20,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r6","pivot":[0,24,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r7","pivot":[0,28,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r8","pivot":[0,32,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r9","pivot":[0,36,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r10","pivot":[0,40,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r11","pivot":[0,44,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r12","pivot":[0,48,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r13","pivot":[0,52,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r14","pivot":[0,56,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r15","pivot":[0,60,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r16","pivot":[0,64,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r17","pivot":[0,68,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r18","pivot":[0,72,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r19","pivot":[0,76,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r20","pivot":[0,80,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r21","pivot":[0,84,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r22","pivot":[0,88,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r23","pivot":[0,92,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r24","pivot":[0,96,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r25","pivot":[0,100,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r26","pivot":[0,104,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r27","pivot":[0,108,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r28","pivot":[0,112,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r29","pivot":[0,116,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r30","pivot":[0,120,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r31","pivot":[0,124,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r32","pivot":[0,128,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r33","pivot":[0,132,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r34","pivot":[0,136,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r35","pivot":[0,140,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r36","pivot":[0,144,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r37","pivot":[0,148,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r38","pivot":[0,152,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r39","pivot":[0,156,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r40","pivot":[0,160,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r41","pivot":[0,164,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r42","pivot":[0,168,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r43","pivot":[0,172,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r44","pivot":[0,176,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r45","pivot":[0,180,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r46","pivot":[0,184,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r47","pivot":[0,188,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r48","pivot":[0,192,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r49","pivot":[0,196,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r50","pivot":[0,200,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r51","pivot":[0,204,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r52","pivot":[0,208,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r53","pivot":[0,212,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r54","pivot":[0,216,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r55","pivot":[0,220,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r56","pivot":[0,224,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r57","pivot":[0,228,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r58","pivot":[0,232,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r59","pivot":[0,236,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r60","pivot":[0,240,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r61","pivot":[0,244,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r62","pivot":[0,248,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r63","pivot":[0,252,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r64","pivot":[0,256,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r65","pivot":[0,260,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r66","pivot":[0,264,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r67","pivot":[0,268,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r68","pivot":[0,272,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r69","pivot":[0,276,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r70","pivot":[0,280,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r71","pivot":[0,284,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r72","pivot":[0,288,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r73","pivot":[0,292,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r74","pivot":[0,296,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r75","pivot":[0,300,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r76","pivot":[0,304,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r77","pivot":[0,308,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r78","pivot":[0,312,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r79","pivot":[0,316,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r80","pivot":[0,320,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r81","pivot":[0,324,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r82","pivot":[0,328,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r83","pivot":[0,332,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r84","pivot":[0,336,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r85","pivot":[0,340,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r86","pivot":[0,344,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r87","pivot":[0,348,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r88","pivot":[0,352,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r89","pivot":[0,356,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r90","pivot":[0,360,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r91","pivot":[0,364,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r92","pivot":[0,368,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r93","pivot":[0,372,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r94","pivot":[0,376,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r95","pivot":[0,380,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r96","pivot":[0,384,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r97","pivot":[0,388,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r98","pivot":[0,392,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r99","pivot":[0,396,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r100","pivot":[0,400,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r101","pivot":[0,404,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r102","pivot":[0,408,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r103","pivot":[0,412,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r104","pivot":[0,416,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r105","pivot":[0,420,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r106","pivot":[0,424,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r107","pivot":[0,428,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r108","pivot":[0,432,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r109","pivot":[0,436,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r110","pivot":[0,440,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r111","pivot":[0,444,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r112","pivot":[0,448,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r113","pivot":[0,452,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r114","pivot":[0,456,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r115","pivot":[0,460,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r116","pivot":[0,464,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r117","pivot":[0,468,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r118","pivot":[0,472,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r119","pivot":[0,476,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r120","pivot":[0,480,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r121","pivot":[0,484,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r122","pivot":[0,488,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r123","pivot":[0,492,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r124","pivot":[0,496,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r125","pivot":[0,500,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r126","pivot":[0,504,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_r127","pivot":[0,508,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"fist_r","pivot":[0,18,0],"boxes":[{"uv":[0,58],"from":[-3.5,0,-3.5],"size":[7,7,7]},{"uv":[84,72],"from":[-2.5,-1,-2.5],"size":[5,2,5]}],"children":[]}]}]},{"name":"arm_l","pivot":[13,-15,0],"boxes":[],"children":[{"name":"pauldron_l","pivot":[0,0,0],"boxes":[{"uv":[96,58],"from":[-3,-3,-3],"size":[6,6,6]}],"children":[]},{"name":"chain_l","pivot":[0,3,0],"boxes":[],"children":[{"name":"seg_l0","pivot":[0,0,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_l1","pivot":[0,4,0],"boxes":[{"uv":[12,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[66,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_l2","pivot":[0,8,0],"boxes":[{"uv":[18,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_l3","pivot":[0,12,0],"boxes":[{"uv":[24,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[78,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"seg_l4","pivot":[0,16,0],"boxes":[{"uv":[6,83],"from":[-1.5,0,0],"size":[3,4,0],"faces":["north"]},{"uv":[60,72],"from":[0,0,-1.5],"size":[0,4,3],"faces":["west"]}],"children":[]},{"name":"fist_l","pivot":[0,18,0],"boxes":[{"uv":[0,58],"from":[-3.5,0,-3.5],"size":[7,7,7]},{"uv":[84,72],"from":[-2.5,-1,-2.5],"size":[5,2,5]}],"children":[]}]}]}]}]}],"image":"data:image/png;base64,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","egg":"data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAABAAAAAQCAYAAAAf8/9hAAACYElEQVR4nH1TTU9TQRQ9M2+AQitYChVbCqWlBQwWjZGEkKiJifEjunJh4h9wqwvZstCN/gH/gDt0odEYEheaiNFogqgxaelDC5RNISm11GLfXDP3AbGATjKZ5M4555575j2Bf6x4coT8gUNYK6wAQsBOz4n9cGq/4uj4BWpu8cJxHESigyDSABHZmc97ROTuQiyZoiaPB1prWEpBa4frZ85d47v/CsSTIxSO9AMEvLoXBGmN/oHjeDbph52ZRUdnCLFEvYiq1yN4mr1QSuHW42Pw+t4hm57FpUmwI7PFriHE5as36OnUA3ElFabTiSCCB5pABDhEqDkahfImpACkECj8rGLT0Xj/fRVvsgWWUvb8HCsttxzBk/U2eH57TV6wLItDrP7aQG9sGD/sL9golziTlc0agALOXrxOKtafQqVcIq+vlYUMwLIUnFqNn8+s3MJXzsMdQeBwqA+tbQHKLXyD3HbACRBxx6nbCtVqBY8mGjB9p52J03cDkFKgu3cA0pIoFdfQ0zcEeXLsPKuaHY0fhRCSG5u3941PoHH0Jt+50Qss5zJ8mmYvnz8Uys58gj/QxYSFHTcuoPL2PjxNFlcaLMnjuc2kgbjI1IlTVC4VcbC9E1Jafz0oGRsMNuLmZbaDDfck8GHmBfJLtpBzH18LAzBkc0aiQzyzYRgSkzVBSIGucIwd5Bczrgv2urXGYh001heAJQUcTWhUEpoATQQlBWqaYAn3bsYumM3cuu8q1B03PRGKxDmDnugQlnJpnt04zC9muZ5fyu7w9v1FB4dHab24ymMwaMvu8uL8HvwfXTogMScAG6EAAAAASUVORK5CYII=","glow":"data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAIAAAACACAYAAADDPmHLAAAAtklEQVR4nO3YMQoCMRAF0GHZxkPYCGKllYVn8BqCR/QCVh7Aw9hsJBH7LQyzwnsw8PObpJoiEQAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA8A9ej2sp5Vm+55prl/sqAAAAAADIc79s2l95nZp/3TPfEAn2h13XzHxjJFid1jEet5/coWfhG6BdPJzb9OpZ8AaopunWtQcAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAiDRvUttNx/n8KEsAAAAASUVORK5CYII="},"marionette":{"texture":"marionette","size":[64,64],"parts":[{"name":"all","pivot":[0,24,0],"boxes":[],"children":[{"name":"rig","pivot":[0,-48,0],"boxes":[],"children":[{"name":"lamp","pivot":[0,16,0],"boxes":[],"children":[{"name":"cross","pivot":[0,0,0],"boxes":[{"uv":[0,30],"from":[-6.5,-1,-0.5],"size":[13,1,1]},{"uv":[28,0],"from":[-0.5,-1,-5.5],"size":[1,1,6]},{"uv":[28,7],"from":[-5,-1,-5.5],"size":[10,1,1]}],"children":[]},{"name":"string_arm_l","pivot":[6,-0.5,0],"boxes":[{"uv":[32,9],"from":[-0.5,0,-0.5],"size":[1,16,1]}],"children":[]},{"name":"string_arm_r","pivot":[-6,-0.5,0],"boxes":[{"uv":[32,9],"from":[-0.5,0,-0.5],"size":[1,16,1]}],"children":[]},{"name":"string_leg_l","pivot":[4.5,-0.5,-5],"boxes":[{"uv":[32,9],"from":[-0.5,0,-0.5],"size":[1,16,1]}],"children":[]},{"name":"string_leg_r","pivot":[-4.5,-0.5,-5],"boxes":[{"uv":[32,9],"from":[-0.5,0,-0.5],"size":[1,16,1]}],"children":[]},{"name":"neck","pivot":[0,0,0],"boxes":[{"uv":[28,9],"from":[-0.5,0,-0.5],"size":[1,2,1]}],"children":[{"name":"head","pivot":[0,5,0],"boxes":[{"uv":[0,0],"from":[-3,-3,-3],"size":[6,6,6]}],"children":[{"name":"jaw","pivot":[0,1,-2.5],"boxes":[{"uv":[18,25],"from":[-2,0,-1],"size":[4,2,2]}],"children":[]}]},{"name":"torso","pivot":[0,8,0],"boxes":[{"uv":[18,22],"from":[-1,0,-1],"size":[2,1,2]},{"uv":[0,12],"from":[-5,1,-2],"size":[10,2,4]},{"uv":[0,18],"from":[-3,3,-1.5],"size":[6,4,3]},{"uv":[18,18],"from":[-1.5,7,-1],"size":[3,2,2]},{"uv":[0,25],"from":[-3,9,-1.5],"size":[6,2,3]}],"children":[{"name":"arm_l","pivot":[6,2,0],"boxes":[{"uv":[44,9],"from":[-1.5,-1.5,-1.5],"size":[3,3,3]},{"uv":[36,9],"from":[-1,-1,-1],"size":[2,7,2]}],"children":[{"name":"fore_l","pivot":[0,6,0],"boxes":[{"uv":[44,15],"from":[-1.5,-1,-1.5],"size":[3,2,3]},{"uv":[36,18],"from":[-1,0,-1],"size":[2,6,2]},{"uv":[44,20],"from":[-1.5,6,-1.5],"size":[3,2,3]}],"children":[]}]},{"name":"arm_r","pivot":[-6,2,0],"boxes":[{"uv":[44,9],"from":[-1.5,-1.5,-1.5],"size":[3,3,3]},{"uv":[36,9],"from":[-1,-1,-1],"size":[2,7,2]}],"children":[{"name":"fore_r","pivot":[0,6,0],"boxes":[{"uv":[44,15],"from":[-1.5,-1,-1.5],"size":[3,2,3]},{"uv":[36,18],"from":[-1,0,-1],"size":[2,6,2]},{"uv":[44,20],"from":[-1.5,6,-1.5],"size":[3,2,3]}],"children":[]}]},{"name":"leg_l","pivot":[2,10,0],"boxes":[{"uv":[0,32],"from":[-1,0,-1],"size":[2,7,2]}],"children":[{"name":"shin_l","pivot":[0,7,0],"boxes":[{"uv":[8,32],"from":[-1.5,-1,-1.5],"size":[3,2,3]},{"uv":[20,32],"from":[-1,0,-1],"size":[2,5,2]}],"children":[{"name":"foot_l","pivot":[0,5,0],"boxes":[{"uv":[28,32],"from":[-1,0,-3],"size":[2,1,4]}],"children":[]}]}]},{"name":"leg_r","pivot":[-2,10,0],"boxes":[{"uv":[0,32],"from":[-1,0,-1],"size":[2,7,2]}],"children":[{"name":"shin_r","pivot":[0,7,0],"boxes":[{"uv":[8,32],"from":[-1.5,-1,-1.5],"size":[3,2,3]},{"uv":[20,32],"from":[-1,0,-1],"size":[2,5,2]}],"children":[{"name":"foot_r","pivot":[0,5,0],"boxes":[{"uv":[28,32],"from":[-1,0,-3],"size":[2,1,4]}],"children":[]}]}]}]}]}]}]}]}],"image":"data:image/png;base64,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","egg":"data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAABAAAAAQCAYAAAAf8/9hAAAB9UlEQVR4nK1STU8TURQ99820tCUpDh/SUKZ1YdNpaUgIMV24YmWoIf4GFddGdy7cudL4E3DlwsQNMQYTY1iSAAkbg99uCE0rUk2rDNCZedfMG4uFKay8mzfvzr3nnXPuBc6IBzMT/OLGFT6rhk77cf1SnluVEhgM49UmFtY+9qzVeyVvli2eK2awe2cWLBnpqo2hZD8/fLMRAqGTidmLKb5sDkEQwZXyKO/rWK3+wNLn+rEe6r7Mly2eGoxjOpeFZEZEE6i1bAXm31+//YL4wAAedTERIU2CVEMsoqHtBgzMESMoJsJm9fuxetH5uFW2uFIw4UiJqCZQevwMiagOjQiRe/fheFIZWrEyuFrMcAjAlYySmVINPsgiFnHguCAirMgVBaYLoWQpQ3pN4f32Dr7tHWLn9z7i809Q9yRyY8Nw7j6HQ4CrWARSwh4QoAlCny6QHj6nmPh1X+sNRHWh3Ka/ZiYTsTCDkWQ/qs09DBoGFpbXERECkn1pgZE+9fz4qHq9ae+HGfz8ZSuj2p5EfjwV7MR0AZMXxpT2XHpUsTp0PVDX9Knbg0ohw7dnpvCptqvG2RmdJxlCENqeh7XtBp6u/1vr8CZaJl+byCq9/mt9uobzRhK1RhNLH7bw8t3W6ZvYiblilhOxKFr2wZHj/nGy+b/EHw/0sLgxcpLUAAAAAElFTkSuQmCC","blocks":{"lantern":"data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAABAAAAAwCAMAAAAvgQplAAAANlBMVEUAAACaUDinWkDCa0xGgk1psm6Z65llrWqP35H////c+NzJ6cro8Oja59y/4sGK14tjqmmEQSvC7P2WAAAAAXRSTlMAQObYZgAAAIxJREFUeNrdkEsOQyEIRfk8kfdF9r/ZljhARk06anoGRokXyAFwRIcVdMd5Y8R4EzPNCoLHubW2rQVqIo0gmFmW/RCGhOXYhdceEcEZQc8piSNRbpY/cjHiN5RNszD52DRJvvLRe/XRVXvxodepxYeelxYfEfkbH2NUH8NsFB92P1Z82HNb8RGRH/TxAh7DBu+dAq5WAAAAAElFTkSuQmCC","chain":"data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAABAAAAAQAgMAAABinRfyAAAADFBMVEUAAACyYkenWkCEQSsOVanlAAAAAXRSTlMAQObYZgAAACZJREFUeNpjYDZgYGDIfgAkehiA4OcCIMEEEkOTOAMifsFlcWkDAPM1DE2CA2skAAAAAElFTkSuQmCC"}},"soulwick":{"texture":"soulwick","size":[128,64],"parts":[{"name":"all","pivot":[0,24,0],"boxes":[],"children":[{"name":"body","pivot":[0,-17,0],"boxes":[],"children":[{"name":"chest","pivot":[0,0,0],"boxes":[{"uv":[46,17],"from":[-4,-6,-3],"size":[8,7,6]}],"children":[]},{"name":"robe_0","pivot":[0,-1,0],"boxes":[{"uv":[72,0],"from":[-5,0,-4],"size":[10,7,8],"faces":["down","west","north","east","south"]}],"children":[{"name":"robe_1","pivot":[0,4,0],"boxes":[{"uv":[0,31],"from":[-4,0,-3],"size":[8,7,6],"faces":["west","north","east","south"]}],"children":[{"name":"robe_2","pivot":[0,4.5,0],"boxes":[{"uv":[32,44],"from":[-3,0,-2],"size":[6,6,4],"faces":["west","north","east","south"]}],"children":[{"name":"robe_3","pivot":[0,4,0],"boxes":[{"uv":[26,54],"from":[-1.5,0,-1],"size":[3,5,2],"faces":["west","north","east","south"]}],"children":[]}]}]},{"name":"rag_0","pivot":[-3.6,4,-3.7],"boxes":[{"uv":[20,54],"from":[-1.5,0,0],"size":[3,7,0],"faces":["north"]}],"children":[]},{"name":"rag_1","pivot":[3.4,4,-3.8],"boxes":[{"uv":[84,44],"from":[-1.5,0,0],"size":[3,8,0],"faces":["north"]}],"children":[]},{"name":"rag_2","pivot":[-3.2,4,3.8],"boxes":[{"uv":[78,44],"from":[-1.5,0,0],"size":[3,9,0],"faces":["north"]}],"children":[]},{"name":"rag_3","pivot":[3.7,4,3.7],"boxes":[{"uv":[20,54],"from":[-1.5,0,0],"size":[3,7,0],"faces":["north"]}],"children":[]}]},{"name":"cape","pivot":[0,-5,4.2],"boxes":[{"uv":[0,54],"from":[-5,0,0],"size":[10,7,0],"faces":["south"]}],"children":[{"name":"cape_1","pivot":[0,7,0],"boxes":[{"uv":[52,44],"from":[-5,0,0],"size":[10,9,0],"faces":["south"]}],"children":[]}]},{"name":"mantle","pivot":[0,-6,0],"boxes":[{"uv":[0,17],"from":[-7,0,-4.5],"size":[14,5,9],"faces":["down","west","north","east","south"]},{"uv":[78,31],"from":[-5,-1.2,-4],"size":[10,2,8],"faces":["down","west","north","east","south"]}],"children":[]},{"name":"arm_l","pivot":[6,-4.5,0],"boxes":[{"uv":[62,31],"from":[-2,-1.5,-2],"size":[4,8,4]}],"children":[{"name":"fore_l","pivot":[0,5.5,0],"boxes":[{"uv":[74,17],"from":[-2.5,-0.5,-2.5],"size":[5,8,5],"faces":["down","west","north","east","south"]},{"uv":[90,44],"from":[-1,2,-1],"size":[2,5,2]}],"children":[{"name":"hand_l","pivot":[0,6.6,0],"boxes":[{"uv":[76,54],"from":[-1.5,0,-1],"size":[3,2,2]}],"children":[{"name":"finger_l0","pivot":[-1.1,1.6,-0.5],"boxes":[{"uv":[62,54],"from":[-0.5,0,-0.5],"size":[1,3,1]}],"children":[{"name":"claw_l0","pivot":[0,2.8,0],"boxes":[{"uv":[66,54],"from":[-0.5,0,-0.5],"size":[1,3,1]}],"children":[]}]},{"name":"finger_l1","pivot":[0,1.6,-0.6],"boxes":[{"uv":[52,54],"from":[-0.5,0,-0.5],"size":[1,4,1]}],"children":[{"name":"claw_l1","pivot":[0,3.8,0],"boxes":[{"uv":[66,54],"from":[-0.5,0,-0.5],"size":[1,3,1]}],"children":[]}]},{"name":"finger_l2","pivot":[1.1,1.6,-0.5],"boxes":[{"uv":[62,54],"from":[-0.5,0,-0.5],"size":[1,3,1]}],"children":[{"name":"claw_l2","pivot":[0,2.8,0],"boxes":[{"uv":[66,54],"from":[-0.5,0,-0.5],"size":[1,3,1]}],"children":[]}]},{"name":"finger_l3","pivot":[-1.4,1.6,0.6],"boxes":[{"uv":[86,54],"from":[-0.5,0,-0.5],"size":[1,2,1]}],"children":[{"name":"claw_l3","pivot":[0,1.8,0],"boxes":[{"uv":[66,54],"from":[-0.5,0,-0.5],"size":[1,3,1]}],"children":[]}]}]}]}]},{"name":"arm_r","pivot":[-6,-4.5,0],"boxes":[{"uv":[62,31],"from":[-2,-1.5,-2],"size":[4,8,4]}],"children":[{"name":"fore_r","pivot":[0,5.5,0],"boxes":[{"uv":[74,17],"from":[-2.5,-0.5,-2.5],"size":[5,8,5],"faces":["down","west","north","east","south"]},{"uv":[90,44],"from":[-1,2,-1],"size":[2,5,2]}],"children":[{"name":"hand_r","pivot":[0,6.6,0],"boxes":[{"uv":[76,54],"from":[-1.5,0,-1],"size":[3,2,2]}],"children":[{"name":"finger_r0","pivot":[-1.1,1.6,-0.5],"boxes":[{"uv":[62,54],"from":[-0.5,0,-0.5],"size":[1,3,1]}],"children":[{"name":"claw_r0","pivot":[0,2.8,0],"boxes":[{"uv":[66,54],"from":[-0.5,0,-0.5],"size":[1,3,1]}],"children":[]}]},{"name":"finger_r1","pivot":[0,1.6,-0.6],"boxes":[{"uv":[52,54],"from":[-0.5,0,-0.5],"size":[1,4,1]}],"children":[{"name":"claw_r1","pivot":[0,3.8,0],"boxes":[{"uv":[66,54],"from":[-0.5,0,-0.5],"size":[1,3,1]}],"children":[]}]},{"name":"finger_r2","pivot":[1.1,1.6,-0.5],"boxes":[{"uv":[62,54],"from":[-0.5,0,-0.5],"size":[1,3,1]}],"children":[{"name":"claw_r2","pivot":[0,2.8,0],"boxes":[{"uv":[66,54],"from":[-0.5,0,-0.5],"size":[1,3,1]}],"children":[]}]},{"name":"finger_r3","pivot":[1.4,1.6,0.6],"boxes":[{"uv":[86,54],"from":[-0.5,0,-0.5],"size":[1,2,1]}],"children":[{"name":"claw_r3","pivot":[0,1.8,0],"boxes":[{"uv":[66,54],"from":[-0.5,0,-0.5],"size":[1,3,1]}],"children":[]}]}]}]}]},{"name":"hood","pivot":[0,-6,0],"boxes":[],"children":[{"name":"cowl","pivot":[0,0,0],"boxes":[{"uv":[0,0],"from":[-5,-7,-5],"size":[10,8,9],"faces":["down","west","north","east","south"]},{"uv":[28,31],"from":[-4,-9.5,-5.6],"size":[8,3,9]},{"uv":[38,0],"from":[-4.5,-6.6,-4.6],"size":[9,7,8],"faces":["west","east","south"]},{"uv":[98,44],"from":[-2,-10.2,-7.4],"size":[4,3,4]}],"children":[{"name":"peak","pivot":[0,-6.5,3],"boxes":[{"uv":[0,44],"from":[-3,-2.4,-0.5],"size":[6,6,4]}],"children":[{"name":"peak_1","pivot":[0,0.5,3],"boxes":[{"uv":[20,44],"from":[-1.5,-1.5,-0.5],"size":[3,7,3]}],"children":[]}]}]},{"name":"hook","pivot":[0,-9,0],"boxes":[],"children":[{"name":"lamp","pivot":[0,9,0],"boxes":[{"uv":[94,17],"from":[-3,-7,-3],"size":[6,7,6]},{"uv":[36,54],"from":[-2,-9,-2],"size":[4,2,4]}],"children":[{"name":"loop","pivot":[0,0,0],"boxes":[{"uv":[90,54],"from":[-1.5,-11,0],"size":[3,2,0],"faces":["north"]},{"uv":[56,54],"from":[0,-11,-1.5],"size":[0,2,3],"faces":["west"]}],"children":[]},{"name":"links","pivot":[0,0,0],"boxes":[{"uv":[70,54],"from":[-1.5,-14,0],"size":[3,4,0],"faces":["north"]},{"uv":[72,44],"from":[0,-15,-1.5],"size":[0,6,3],"faces":["west"]}],"children":[]}]}]}]}]}]}],"image":"data:image/png;base64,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","egg":"data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAABAAAAAQCAYAAAAf8/9hAAABvUlEQVR4nKVTTU/bQBB9Y4WGEMUhfDgKyIkigVrunDjAif/T/1KpJ65IXCpVPUWIe39AhVQkRIDQQBMBiYmza1M81e7iRI7NibFkWTM7b957swbeGfRWwW1+Yil8zBeKYGbcXJ5lns291ezUGhh5j7AXl3UukGPu33VSIDSbWK26HIQys2yXKykmueTkLbbLS/jTucCKWweI8C8MdO2h20W5sgoi4k779wTESs5nkGVSDGC/9RO7hy0wR6ZGBCnG2R64zS2u1uoQwtfMVdNXB+g7DrYVmoLgCNW1Bp5DyYOHHiUAWE0hAtGU1GcBeFfelB0ROFJspmFN3CQjKwwEopcX7B2dYHg50CvcO2xpQwnWRGJKArOZEAN929lM2gMCq4df9WRtQQofgRSoNz9qqv7IQ6lc0bUn79FYOwNgqdfxjwOOJ8daY1/UxCiKtADDwsT3oy88YXB6+gtqt1KMeaFoaw+U1liSNu+1tX93DbWBdvtcJ1I3cXG5yuvuht6IPxqiWLTN99MQY3+I3u11oifzB3FqDVbUn0OJD/mC2U4oMbj/mzo/cxNN5PMFRZUU1dzcHHq3V1QqGTNn4z9LBssk2Tn0vQAAAABJRU5ErkJggg==","glow":"data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAIAAAABACAYAAADS1n9/AAABP0lEQVR4nO3ZP0rDYBgH4K/WQ2QJiAiCf6AgnsC7OAjas9jBwRt4AU/gJkJBHBycumRxEISiUCItrdba2qgpJunzQMmbj3xvCL+XZkgIAAAAACyFWiiBuNmKRnXn9CRZ1P642Yp+07/MCj0Aw+DewxtKfhLSvB7x2HBMWoZhWAnl0A+pMTxG34U2I/zx/d/dI5pzTeUUfQDGQ/lLOFP7xB+DNPWYddDKrOgDkEz55dan8/Uv/tO5V0Bx9INpj8LLGszwumRi/6z+yZQaAAAAAKqh0F8Dq65+dp5u7u0P6vub69A7OqzluZ7F6gKei4zWtnbCwcb6oH7pdsNDzusU3PHjU/r8mqZXvTTt13mvV+FrYOW16yE0eotbn8cr4B9d3t6FsLsdLkZ1zusAAAAAAAAAAAAAAAAAAAAAAIQyewPk28gq6FqSCAAAAABJRU5ErkJggg=="}};
window.RIGS = {
chainwarden: (() => {
const rad = d => d * Math.PI / 180;
const clamp = (v, a = 0, b = 1) => Math.max(a, Math.min(b, v));
const ease = t => { t = clamp(t); return t * t * (3 - 2 * t); };
const lerp = (a, b, k) => a + (b - a) * k;

// ============================================================================================
// THE MOVEMENT. Everything from here to the next rule is written again, line for line, in
// client/.../ChainwardenRenderer.java (Model.setupAnim): change one, change the other.
// Angles are the game's own (radians on the parts), lengths are pixels, times are ticks.
// ============================================================================================
const NORMAL = 0, FALLING = 1, UNFOLDING = 2, THROWING = 3, HAULING = 4, SETTLING = 5;
const UNFOLD_TICKS = 40, THROW_TICKS = 16, HAUL_TICKS = 50, SETTLE_TICKS = 30;
const SLAM_TICKS = 20, SLAM_HIT = 8, PULL_TICKS = 30, PULL_HIT = 10, PULL_DRAG_END = 22;
const SEGMENT = 4, SEGMENTS_R = 128, SEGMENTS_L = 5, CHAIN = 18, LEG = 16, FIST = 7, PAULDRON = 3;
// Where things sit on the body, above its hips: the lantern's underside, the shoulders, and the lantern's size in its chest.
const LAMP_SEAT = 6, SHOULDER_X = 13, SHOULDER_Y = 15, LAMP_BIG = 1.3, LAMP_HEIGHT = 9;
// Folded, the cage is this much of its size (and so inside the lantern); a lantern hangs by a link of chain this long.
const SHELL_FOLDED = 0.26, LINK = 6;
// A hanging lantern's underside is this far under the ceiling.
const HANG_DROP = 15;

/** Points a part that hangs down (+y) at a point given from its own pivot: its xRot, its yRot and how far away the point is. */
function aim(tx, ty, tz) {
  const len = Math.max(0.001, Math.hypot(tx, ty, tz));
  const x = -Math.acos(clamp(ty / len, -1, 1));
  const y = Math.hypot(tx, tz) < 0.01 ? 0 : Math.atan2(-tx, -tz);
  return [x, y, len];
}

/** A point given from a part's pivot, as that part sees it once turned (its zRot, yRot and xRot undone in turn). */
function unturn(x, y, z, xRot, yRot, zRot) {
  let c = Math.cos(zRot), n = Math.sin(zRot);
  const x1 = c * x + n * y, y1 = -n * x + c * y;
  c = Math.cos(yRot); n = Math.sin(yRot);
  const x2 = c * x1 - n * z, z2 = n * x1 + c * z;
  c = Math.cos(xRot); n = Math.sin(xRot);
  return [x2, c * y1 + n * z2, -n * y1 + c * z2];
}

/**
 * s: age, walkPos, walkSpeed, kind, kindTime, slam (ticks into the slam, or -1), pull (ticks into the
 * chain pull, or -1), pullX/Y/Z (what it pulls, from its feet, in the model's space), anchor (the ceiling
 * it hauls itself up to, pixels above its feet), headYaw and headPitch (degrees).
 */
function pose(P, s) {
  const t = s.age / 20, breath = Math.sin(t * 1.8);
  // ---- how far unfolded: 0 the lantern alone, 1 the whole Chainwarden ----
  let k = 1, hop = 0, dip = 0, haul = 0, drop = 0;
  if (s.kind === FALLING) { k = 0; drop = 1; }
  else if (s.kind === UNFOLDING) {
    const u = s.kindTime;
    k = ease((u - 8) / 26);
    // It lands with two bounces before anything moves, and sinks a little on its new legs at the end.
    hop = u < 5 ? Math.sin(u / 5 * Math.PI) * 2.5 : u < 8 ? Math.sin((u - 5) / 3 * Math.PI) * 0.8 : 0;
    dip = u > 33 ? Math.sin(clamp((u - 33) / 7) * Math.PI) * 1.5 : 0;
    drop = Math.max(0, 1 - u);
  } else if (s.kind === SETTLING) {
    k = 1 - ease(s.kindTime / (SETTLE_TICKS - 4));
  } else if (s.kind === HAULING) {
    haul = clamp(s.kindTime / HAUL_TICKS);
    k = 1 - ease((haul - 0.12) / 0.8);
  }
  // A lantern again, hanging: it is drawn as one that hangs (a link of chain on top, not a handle).
  const hang = s.kind === FALLING || s.kind === HAULING && k < 0.04;
  // The parts come out of the lantern in turn: the cage from inside it, shoulders, head, fists and chain, and last the legs, which stand it up.
  const seat = ease(k * 2.4), gShell = k > 0 ? lerp(SHELL_FOLDED, 1, seat) : 0;
  const gArm = ease(k * 2.4 - 0.5), gHead = ease(k * 2.4 - 0.7) + Math.sin(clamp(k * 2.4 - 0.7) * Math.PI) * 0.12;
  const gFist = ease(k * 2.4 - 0.9), paid = ease(k * 2.4 - 1.0), gLeg = ease(k * 2.2 - 1.1);
  const hip = LEG * gLeg - dip, lampScale = lerp(1, LAMP_BIG, seat), lampOff = LAMP_SEAT * seat + hop + drop;

  // ---- standing and walking ----
  const walk = Math.min(1, s.walkSpeed * 2.2) * k, phase = s.walkPos * 0.6;
  const stride = Math.sin(phase) * walk, bob = Math.abs(Math.cos(phase)) * 1.2 * walk;
  let bodyX = (2 + breath * 0.8 + walk * 3) * k, bodyY = 0, bodyZ = stride * 3;
  let headX = (s.headPitch - breath * 0.8) * k, headY = clamp(s.headYaw, -60, 60) * k;
  let legR = stride * 24, legL = -stride * 24;
  // Each arm is a chain: where it swings from the shoulder (degrees from straight down, forward negative), how far the
  // chain bends from that as it lags behind, and how far it leans out sideways.
  let armR = (Math.sin(t * 1.8 + 0.5) * 3 - stride * 18) * k, armL = (Math.sin(t * 1.8 + 0.9) * 3 + stride * 18) * k;
  let bendR = Math.sin(phase - 0.9) * 10 * walk, bendL = -Math.sin(phase - 0.9) * 10 * walk;
  let spread = (4 + breath) * k, lengthR = CHAIN * paid;
  const lengthL = CHAIN * paid;

  // ---- the slam: both fists up over its head, held a beat, down on what it fights, and back ----
  if (s.slam >= 0) {
    const q = s.slam, r = ease(q / SLAM_HIT), st = ease((q - SLAM_HIT) / 2), c = ease((q - 12) / (SLAM_TICKS - 12));
    const a = q < SLAM_HIT ? -165 * r : q < SLAM_HIT + 2 ? lerp(-165, -38, st) : lerp(-38, 0, c);
    const bend = q < SLAM_HIT ? 30 * Math.sin(r * Math.PI) : q < SLAM_HIT + 2 ? -32 * Math.sin(st * Math.PI) : 9 * Math.sin((q - 10) * 1.3) * Math.exp(-(q - 10) * 0.35);
    armR = armL = a; bendR = bendL = bend; spread = 6;
    bodyX = q < SLAM_HIT ? lerp(2, -9, r) : q < SLAM_HIT + 2 ? lerp(-9, 17, st) : lerp(17, 2, c);
    headX += q < SLAM_HIT ? -12 * r : q < SLAM_HIT + 2 ? lerp(-12, 10, st) : lerp(10, 0, c);
  }
  // ---- the chain pull: it turns its right shoulder to what it pulls, and leans back as it drags ----
  let point = 0;
  if (s.pull >= 0) {
    const q = s.pull;
    point = ease(q / 6) * (1 - ease((q - 24) / (PULL_TICKS - 24)));
    bodyY = 10 * point; armL = lerp(armL, 14, point);
    if (q >= PULL_HIT && q < PULL_DRAG_END) bodyX = lerp(bodyX, -6, ease((q - PULL_HIT) / 3));
  }
  // ---- going back: it looks up and throws; then it hangs from the chain, legs dangling ----
  let raise = 0, up = 0;
  if (s.kind === THROWING) {
    raise = ease(s.kindTime / 8);
    headX = lerp(headX, -38, raise); headY *= 1 - raise; bodyX = lerp(bodyX, -5, raise);
  } else if (s.kind === HAULING) {
    // Its lantern's underside goes from its place in the chest to where a lantern hangs under that ceiling.
    up = lerp(LEG + LAMP_SEAT, s.anchor - HANG_DROP, ease(haul)) - (hip + lampOff);
    legR = 6 + Math.sin(t * 4) * 5; legL = 6 - Math.sin(t * 4) * 5;
    bodyX = 0; bodyZ = Math.sin(t * 2.2) * 2 * k; armL = Math.sin(t * 2.2 + 1) * 6; headX = -30 * k; headY = 0;
  }

  // ---- the whole figure, its legs and its body ----
  set(P.all, 0, 24 - bob - up, 0);
  P.leg_r.y = P.leg_l.y = -hip;
  scale(P.leg_r, gLeg); scale(P.leg_l, gLeg);
  P.leg_r.xRot = rad(legR); P.leg_l.xRot = rad(legL);
  P.body.y = -hip;
  P.body.xRot = rad(bodyX); P.body.yRot = rad(bodyY); P.body.zRot = rad(bodyZ);
  scale(P.shell, gShell);
  P.head.y = -19 * gShell; scale(P.head, gHead);
  P.head.xRot = rad(headX); P.head.yRot = rad(headY);

  // ---- the lantern: on the floor, then lifted into its chest ----
  P.lamp.y = -lampOff; scale(P.lamp, lampScale);
  P.loop.visible = !hang; P.links.visible = hang;
  P.loop.yRot = P.links.yRot = rad(45);

  // ---- the arms: each shoulder comes out of the lantern's top to its place ----
  const shoulderX = SHOULDER_X * seat, shoulderY = lerp(lampOff + LAMP_HEIGHT * lampScale, SHOULDER_Y, seat);
  let armRX = rad(armR), armRY = 0, armRZ = rad(spread), start = PAULDRON * gArm;
  if (point > 0) {
    // The right arm comes up to point at what it pulls; the chain pays out to it, holds while it is dragged in, and comes back.
    const [lx, ly, lz] = unturn(s.pullX, s.pullY + bob + hip, s.pullZ, P.body.xRot, P.body.yRot, P.body.zRot);
    const [ax, ay, len] = aim(lx + shoulderX, ly + shoulderY, lz);
    const q = s.pull, reach = Math.min(SEGMENTS_R * SEGMENT, Math.max(CHAIN, len - PAULDRON - FIST));
    armRX = lerp(armRX, ax, point); armRY = ay * point; armRZ = lerp(armRZ, 0, point); bendR *= 1 - point;
    lengthR = q < 6 ? CHAIN : q < PULL_HIT ? lerp(CHAIN, reach, ease((q - 6) / (PULL_HIT - 6))) : q < PULL_DRAG_END ? reach : lerp(reach, CHAIN, ease((q - PULL_DRAG_END) / 4));
  }
  if (s.kind === THROWING || s.kind === HAULING) {
    // The right arm swings up and the fist flies to the ceiling; then the chain is as long as from its shoulder to the ceiling, which is
    // what hauls it up. Once it is a lantern again the chain starts above the link the lantern hangs by.
    const [lx, ly, lz] = unturn(0, -s.anchor + bob + up + hip, 0, P.body.xRot, P.body.yRot, P.body.zRot);
    const [ax, ay, len] = aim(lx + shoulderX, ly + shoulderY, lz);
    if (hang) start = LINK;
    const reach = Math.max(0, len - start - FIST * gFist);
    if (s.kind === THROWING) {
      armRX = lerp(armRX, ax, raise); armRY = ay * raise; armRZ = lerp(armRZ, 0, raise); bendR *= 1 - raise;
      lengthR = lerp(CHAIN, reach, ease((s.kindTime - 5) / 8));
    } else { armRX = ax; armRY = ay; armRZ = 0; bendR = 0; lengthR = reach; }
  }
  set(P.arm_r, -shoulderX, -shoulderY, 0); set(P.arm_l, shoulderX, -shoulderY, 0);
  P.arm_r.xRot = armRX; P.arm_r.yRot = armRY; P.arm_r.zRot = armRZ;
  P.arm_l.xRot = rad(armL); P.arm_l.zRot = -rad(spread);
  scale(P.pauldron_r, gArm); scale(P.pauldron_l, gArm);
  P.chain_r.y = start; P.chain_l.y = PAULDRON * gArm;
  P.chain_r.xRot = rad(bendR); P.chain_l.xRot = rad(bendL);
  chain(P, 'r', SEGMENTS_R, lengthR, gFist);
  chain(P, 'l', SEGMENTS_L, lengthL, gFist);
}

/** A chain so long: whole links back from the fist, and at the shoulder one drawn short. The sheets are turned as the game's chains are. */
function chain(P, side, count, length, fist) {
  const whole = Math.floor(length / SEGMENT + 0.0001), rest = length - whole * SEGMENT;
  for (let i = 0; i < count; i++) {
    const seg = P['seg_' + side + i];
    seg.yRot = rad(45);
    if (i < whole) { seg.visible = true; seg.y = length - (i + 1) * SEGMENT; seg.yScale = 1; }
    else if (i === whole && rest > 0.2) { seg.visible = true; seg.y = 0; seg.yScale = rest / SEGMENT; }
    else seg.visible = false;
  }
  const f = P['fist_' + side];
  f.y = length; scale(f, fist);
}
function set(p, x, y, z) { p.x = x; p.y = y; p.z = z; }
function scale(p, g) { p.visible = g > 0.02; p.xScale = p.yScale = p.zScale = g; }
// ============================================================================================

return { pose, NORMAL, UNFOLDING, SETTLING, UNFOLD_TICKS, SETTLE_TICKS, SLAM_TICKS, PULL_TICKS, PULL_HIT, PULL_DRAG_END };
})(),
marionette: (() => {
// <pose>
// ---------------------------------------------------------------------------------------------
// The pose: the twin of client/dev/chickensplash/bookrooms/client/MarionettePose.java. The two are
// kept the same line for line (tools check them against each other), so what plays here is what
// the game draws. Everything is in the game's terms: pixels, y down, degrees.
// ---------------------------------------------------------------------------------------------
const RIG = 0, LAMP = 1, CROSS = 2, STRING_ARM_L = 3, STRING_ARM_R = 4, STRING_LEG_L = 5, STRING_LEG_R = 6, NECK = 7, HEAD = 8, JAW = 9,
  TORSO = 10, ARM_L = 11, FORE_L = 12, ARM_R = 13, FORE_R = 14, LEG_L = 15, SHIN_L = 16, FOOT_L = 17, LEG_R = 18, SHIN_R = 19, FOOT_R = 20, PARTS = 21;
const NAMES = ['rig', 'lamp', 'cross', 'string_arm_l', 'string_arm_r', 'string_leg_l', 'string_leg_r', 'neck', 'head', 'jaw',
  'torso', 'arm_l', 'fore_l', 'arm_r', 'fore_r', 'leg_l', 'shin_l', 'foot_l', 'leg_r', 'shin_r', 'foot_r'];
// The states, as MarionetteEntity has them.
const NORMAL = 0, WAKING = 1, RETURNING = 2, GRABBING = 3, LIFTING = 4, HOLDING = 5, THROWING = 6;
// From the bottom of the lantern's block to the puppet's feet, unfolded: 31 pixels of puppet and one of air.
const HANG = 32;

function sat(x) { return x < 0 ? 0 : x > 1 ? 1 : x; }
function ss(a, b, x) { const t = sat((x - a) / (b - a)); return t * t * (3 - 2 * t); }
function mix(a, b, t) { return a + (b - a) * t; }

function put(o, i, x, y, z, rx, ry, rz, sx, sy, sz) {
  const r = o[i];
  r[0] = x; r[1] = y; r[2] = z; r[3] = rx; r[4] = ry; r[5] = rz; r[6] = sx; r[7] = sy; r[8] = sz;
}

/** A point in part i's own space, moved into its parent's: scaled, turned about x, then y, then z, and moved to the pivot (as ModelPart does). */
function xf(o, i, v) {
  const r = o[i];
  let x = v[0] * r[6], y = v[1] * r[7], z = v[2] * r[8], a, c, s, n;
  a = r[3] * Math.PI / 180; c = Math.cos(a); s = Math.sin(a); n = y * c - z * s; z = y * s + z * c; y = n;
  a = r[4] * Math.PI / 180; c = Math.cos(a); s = Math.sin(a); n = x * c + z * s; z = -x * s + z * c; x = n;
  a = r[5] * Math.PI / 180; c = Math.cos(a); s = Math.sin(a); n = x * c - y * s; y = x * s + y * c; x = n;
  v[0] = x + r[0]; v[1] = y + r[1]; v[2] = z + r[2];
}

/** A string (a box 16 long, hanging down from its pivot) from one point of the lamp's space to another. */
function aim(o, i, ax, ay, az, v, thick) {
  const dx = v[0] - ax, dy = v[1] - ay, dz = v[2] - az, length = Math.sqrt(dx * dx + dy * dy + dz * dz);
  if (length < 0.01 || thick <= 0) { put(o, i, ax, ay, az, 0, 0, 0, 0, 0, 0); return; }
  put(o, i, ax, ay, az, Math.asin(dz / length) * 180 / Math.PI, 0, Math.atan2(-dx, dy) * 180 / Math.PI, thick, length / 16, thick);
}

/**
 * Fills o (PARTS rows of 9: pivot, turn in degrees about x, y, z, scale) and returns the chain's length:
 * the pixels between the ceiling and the top of the lantern's block.
 *   ceiling    pixels from its feet up to the ceiling it hangs from
 *   unfold     0 folded away inside the lantern to 1 out
 *   state, t   what it is doing and the ticks it has been at it
 *   age        its age in ticks
 *   strike     the strike from 0 to 1, or -1 for none
 *   aggro      0 calm to 1 with something to kill
 *   death      ticks since it died, or 0
 */
function pose(o, ceiling, unfold, state, t, age, walkPos, walkSpeed, strike, aggro, headYaw, headPitch, death) {
  const U = sat(unfold);
  // How much of its own life shows: none while it is folded or folding.
  const live = ss(0.86, 1, U);
  // Each part grows out of the one before it, from the lantern down.
  const gCross = ss(0, 0.12, U), gNeckW = ss(0.04, 0.1, U), gNeck = ss(0.04, 0.16, U), gHead = ss(0.16, 0.36, U);
  const gTorsoW = ss(0.28, 0.38, U), gTorso = ss(0.28, 0.52, U);
  const gArm = ss(0.52, 0.7, U), gFore = ss(0.7, 0.86, U), gLeg = ss(0.52, 0.72, U), gShin = ss(0.72, 0.9, U);

  // Hanging there: a slow sway, the head tilting, the hands dangling in front.
  let bob = 0.5 * Math.sin(age * 0.08) * live;
  let rigX = 1.0 * Math.sin(age * 0.037 + 1) * live, rigZ = 1.5 * Math.sin(age * 0.05) * live;
  let neckX = 0, neckZ = 2 * Math.sin(age * 0.05 - 0.6) * live, drop = 0;
  let torsoX = 0, torsoY = 4 * Math.sin(age * 0.03) * live;
  let headX = headPitch * live, headY = headYaw * live, headZ = 6 * Math.sin(age * 0.021) * live;
  let jaw = 0, crossX = 0, crossZ = 2 * Math.sin(age * 0.045) * live, strings = 1, shake = 0;
  let armXL = -20 + 3 * Math.sin(age * 0.06) * live, armXR = -20 + 3 * Math.sin(age * 0.06 + 2) * live, armZ = 6;
  let foreXL = -50 + 5 * Math.sin(age * 0.07 + 1) * live, foreXR = -50 + 5 * Math.sin(age * 0.07 + 3) * live;
  let legXL = -8, legXR = -8, shinXL = 14, shinXR = 14;

  // Something to kill: hands up, head down, the jaw clacking.
  const a = sat(aggro) * live, clack = Math.max(0, Math.sin(age * 0.35));
  armXL -= 15 * a; armXR -= 15 * a; foreXL -= 10 * a; foreXR -= 10 * a; headX += 8 * a;
  jaw = a * clack * clack * 0.8;

  // Moving: the control bar rocks and each knee is pulled up in turn; the puppet trails behind its chain.
  const s = sat(walkSpeed) * live, sw = Math.sin(walkPos * 0.6662);
  const kneeL = Math.max(0, sw), kneeR = Math.max(0, -sw);
  legXL -= 42 * kneeL * s; shinXL += 55 * kneeL * s; legXR -= 42 * kneeR * s; shinXR += 55 * kneeR * s;
  armXL += 12 * sw * s; armXR -= 12 * sw * s;
  bob -= 1.2 * Math.abs(sw) * s; rigX += 2.5 * s; crossZ -= 7 * sw * s; torsoY += 6 * sw * s;

  // The strike: the strings jerk both arms up over its head, then slam them down.
  if (strike >= 0) {
    const up = ss(0, 0.28, strike) * (1 - ss(0.42, 0.56, strike)), down = ss(0.42, 0.56, strike) * (1 - ss(0.66, 1, strike));
    armXL = mix(mix(armXL, -155, up), -48, down); armXR = mix(mix(armXR, -155, up), -48, down);
    foreXL = mix(mix(foreXL, -15, up), -12, down); foreXR = mix(mix(foreXR, -15, up), -12, down);
    armZ = mix(armZ, 3, Math.max(up, down));
    torsoX += -10 * up + 22 * down; bob += -2.5 * up + 1.5 * down;
    jaw = Math.max(jaw, ss(0.15, 0.45, strike) * (1 - ss(0.75, 1, strike)));
    legXL += -10 * up + 18 * down; legXR += -10 * up + 18 * down; shinXL += 20 * down; shinXR += 20 * down;
    crossX += -14 * up + 10 * down; headX += -18 * up + 14 * down;
  }

  // The hoist: both hands out to take hold, up over its head as it reels itself in, a shake at the top, and the throw.
  let hold = 0, hArm = -88, hFore = -6, hTorso = 10, hHead = 0, hLeg = 0, hShin = 0, hJaw = 1;
  if (state == GRABBING) {
    hold = ss(0, 6, t);
  } else if (state == LIFTING) {
    const q = ss(0, 16, t);
    hold = 1; hArm = mix(-88, -132, q); hTorso = mix(10, -6, q); hHead = -25 * q; hLeg = 12 * q; hShin = 16 * q; hJaw = mix(1, 0.3, q);
  } else if (state == HOLDING) {
    hold = 1; hArm = -132 + 4 * Math.sin(t * 2.2); hTorso = -6; hHead = -25; hLeg = 12; hShin = 16; hJaw = 0.5 + 0.5 * Math.sin(t * 1.8);
    bob += 0.6 * Math.sin(t * 2.2); shake = 3 * Math.sin(t * 2.6);
  } else if (state == THROWING) {
    const d = ss(0, 3, t);
    hold = 1 - ss(4, 10, t); hArm = mix(-132, -35, d); hFore = mix(-6, -10, d); hTorso = mix(-6, 26, d); hHead = mix(-25, 12, d);
    hLeg = mix(12, 20, d); hShin = mix(16, 24, d);
  }
  if (hold > 0) {
    armXL = mix(armXL, hArm, hold); armXR = mix(armXR, hArm, hold); foreXL = mix(foreXL, hFore, hold); foreXR = mix(foreXR, hFore, hold);
    armZ = mix(armZ, -5, hold);
    torsoX += hTorso * hold; headX += hHead * hold; legXL += hLeg * hold; legXR += hLeg * hold; shinXL += hShin * hold; shinXR += hShin * hold;
    jaw = Math.max(jaw, hJaw * hold);
  }

  // Folded: forearms up against its arms, knees up against its chest, swinging down as each limb comes out.
  const fArm = ss(0.56, 0.88, U), fFore = ss(0.72, 0.98, U), fLeg = ss(0.54, 0.86, U), fShin = ss(0.74, 1, U);
  armXL = mix(12, armXL, fArm); armXR = mix(12, armXR, fArm); foreXL = mix(-160, foreXL, fFore); foreXR = mix(-160, foreXR, fFore);
  legXL = mix(-125, legXL, fLeg); legXR = mix(-125, legXR, fLeg); shinXL = mix(145, shinXL, fShin); shinXR = mix(145, shinXR, fShin);
  armZ = mix(0, armZ, fArm);
  headX += 30 * (1 - ss(0.3, 0.75, U));
  // It swings as it comes down, and bounces once on its strings as they take its weight.
  const wobble = ss(0.2, 0.5, U) * (1 - U), bounce = sat((U - 0.86) / 0.14);
  rigZ += 4 * Math.sin(U * 38) * wobble; neckX += 6 * Math.sin(U * 29 + 1) * wobble;
  bob += 2.2 * Math.sin(bounce * Math.PI * 3) * (1 - bounce);
  jaw = Math.max(jaw, ss(0.88, 0.94, U) * (1 - ss(0.94, 1, U)));

  // Dead: the strings let go and it falls in a heap under its lantern.
  if (death > 0) {
    const d = ss(0, 9, death);
    strings = 1 - ss(0, 2, death);
    drop = 11 * d * d; neckZ += 14 * d; torsoX += 62 * d; headX += 45 * d; headZ += 20 * d; crossZ += 25 * d;
    armXL = mix(armXL, 8, d); armXR = mix(armXR, -4, d); foreXL = mix(foreXL, -10, d); foreXR = mix(foreXR, -25, d);
    legXL = mix(legXL, -95, d); legXR = mix(legXR, -80, d); shinXL = mix(shinXL, 150, d); shinXR = mix(shinXR, 140, d);
    jaw = Math.max(jaw, d);
  }

  const chain = Math.max(0, ceiling - 16 - HANG * U);
  put(o, RIG, 0, -ceiling, 0, rigX, 0, rigZ, 1, 1, 1);
  put(o, LAMP, 0, 16 + chain + bob, 0, 0, 0, 0, 1, 1, 1);
  put(o, CROSS, 0, 0, 0, crossX, 0, crossZ, gCross, gCross, gCross);
  put(o, NECK, 0, drop, 0, neckX, 0, neckZ, gNeckW, gNeck, gNeckW);
  put(o, HEAD, 0, 5, 0, headX, headY, headZ, gHead, gHead, gHead);
  put(o, JAW, 0, 1 + 1.6 * jaw, -2.5, 12 * jaw, 0, 0, 1, 1, 1);
  put(o, TORSO, 0, 8, 0, torsoX, torsoY, 0, gTorsoW, gTorso, gTorsoW);
  put(o, ARM_L, 6, 2, 0, armXL, 0, -armZ + shake, sat(gArm * 2.5), gArm, sat(gArm * 2.5));
  put(o, ARM_R, -6, 2, 0, armXR, 0, armZ + shake, sat(gArm * 2.5), gArm, sat(gArm * 2.5));
  put(o, FORE_L, 0, 6, 0, foreXL, 0, 0, sat(gFore * 2.5), gFore, sat(gFore * 2.5));
  put(o, FORE_R, 0, 6, 0, foreXR, 0, 0, sat(gFore * 2.5), gFore, sat(gFore * 2.5));
  put(o, LEG_L, 2, 10, 0, legXL, 0, 0, sat(gLeg * 2.5), gLeg, sat(gLeg * 2.5));
  put(o, LEG_R, -2, 10, 0, legXR, 0, 0, sat(gLeg * 2.5), gLeg, sat(gLeg * 2.5));
  put(o, SHIN_L, 0, 7, 0, shinXL, 0, 0, sat(gShin * 2.5), gShin, sat(gShin * 2.5));
  put(o, SHIN_R, 0, 7, 0, shinXR, 0, 0, sat(gShin * 2.5), gShin, sat(gShin * 2.5));
  put(o, FOOT_L, 0, 5, 0, 10 + 0.35 * (shinXL - 14), 0, 0, 1, 1, 1);
  put(o, FOOT_R, 0, 5, 0, 10 + 0.35 * (shinXR - 14), 0, 0, 1, 1, 1);

  // The four strings, from the ends of the control bar to its wrists and knees, wherever those have got to.
  const from = [0, 0, 0], to = [0, 0, 0];
  for (let side = 0; side < 2; side++) {
    const sign = side == 0 ? 1 : -1, arm = side == 0 ? ARM_L : ARM_R, fore = side == 0 ? FORE_L : FORE_R, leg = side == 0 ? LEG_L : LEG_R;
    from[0] = 6 * sign; from[1] = -0.5; from[2] = 0; xf(o, CROSS, from);
    to[0] = 0; to[1] = 6; to[2] = 0; xf(o, fore, to); xf(o, arm, to); xf(o, TORSO, to); xf(o, NECK, to);
    aim(o, side == 0 ? STRING_ARM_L : STRING_ARM_R, from[0], from[1], from[2], to, 0.4 * strings * sat(gFore * 4));
    from[0] = 4.5 * sign; from[1] = -0.5; from[2] = -5; xf(o, CROSS, from);
    to[0] = 0; to[1] = 7; to[2] = 0; xf(o, leg, to); xf(o, TORSO, to); xf(o, NECK, to);
    aim(o, side == 0 ? STRING_LEG_L : STRING_LEG_R, from[0], from[1], from[2], to, 0.4 * strings * sat(gLeg * 4));
  }
  return chain + bob;
}

return { pose, PARTS, NAMES, NORMAL, WAKING, RETURNING, GRABBING, LIFTING, HOLDING, THROWING };
})(),
soulwick: (() => {
const rad = d => d * Math.PI / 180;
const clamp = (v, a = 0, b = 1) => Math.max(a, Math.min(b, v));
const ease = t => { t = clamp(t); return t * t * (3 - 2 * t); };
const lerp = (a, b, k) => a + (b - a) * k;

// ============================================================================================
// THE MOVEMENT. Everything from here to the next rule is written again, line for line, in
// client/.../SoulwickRenderer.java (Model.setupAnim): change one, change the other. The showcase and
// the wiki play this very code (tools/models.py copies it).
// Angles are the game's own (radians on the parts), lengths are pixels, times are ticks.
// ============================================================================================
const NORMAL = 0, DRIFTING = 1, EMERGING = 2, RISING = 3, SETTLING = 4;
const EMERGE_TICKS = 30, RISE_TICKS = 30, SETTLE_TICKS = 30, SLASH_TICKS = 14, SLASH_HIT = 6, DEATH_TICKS = 20;
// Above its feet: the bottom of its chest, where the body hangs from. Above that: the neck. The lantern's height, its size in the hood, and its hook there above the neck.
const CHEST = 17, NECK = 6, LAMP_HEIGHT = 9, LAMP_SMALL = 0.8, HOOK = 8.3;

/** Up to 1 and a little past it before it rests there: cloth thrown open. */
function over(t) { t = clamp(t); return ease(t) + Math.sin(t * Math.PI) * 0.16 * t; }
/** 0 to 1 to 0: rises from a to b, holds, falls from c to d. */
function swell(t, a, b, c, d) { return ease((t - a) / (b - a)) * (1 - ease((t - c) / (d - c))); }

/**
 * s: age, walkPos, walkSpeed, kind, kindTime, slash (ticks into the claw, or -1), aggro (0 to 1: how far roused
 * to a hunt), hurt (1 just hit, down to 0), death (ticks since it died, 0 alive), headYaw and headPitch (degrees).
 */
function pose(P, s) {
  const t = s.age / 20;
  // ---- how far out of the lantern each piece is: 0 none of it, 1 all of it ----
  let lift = 1, cowl = 1, robe = 1, arms = 1, unfurl = 1;
  // bow: its hooded head bent down; reach: its arms thrown up at the ceiling; pour: how far the robe is drawn out long and thin; pool: how far it spreads on the floor.
  let bow = 0, reach = 0, pour = 0, pool = 0, shake = 0, drop = 0;
  let hang = false;
  if (s.kind === DRIFTING) {
    lift = cowl = robe = arms = unfurl = 0;
    drop = 1; hang = true;
  } else if (s.kind === EMERGING) {
    // The lantern rattles; the hood opens out of it and lifts it off the floor, the robe pouring down under it; then the arms, and last the head comes up.
    const u = s.kindTime / EMERGE_TICKS;
    shake = Math.sin(s.kindTime * 2.6) * 9 * swell(u, 0, 0.06, 0.12, 0.3);
    cowl = over((u - 0.1) / 0.32);
    lift = over((u - 0.14) / 0.5);
    robe = ease((u - 0.18) / 0.4);
    arms = ease((u - 0.4) / 0.22);
    unfurl = over((u - 0.52) / 0.44);
    bow = swell(u, 0.12, 0.35, 0.62, 0.96);
    pour = swell(u, 0.2, 0.4, 0.55, 0.9);
    drop = Math.max(0, 1 - s.kindTime);
  } else if (s.kind === RISING) {
    // It gathers itself and throws its arms up; the lantern goes and drags the cloak up after it, thinner and thinner, into itself.
    const u = s.kindTime / RISE_TICKS;
    reach = swell(u, 0, 0.26, 0.5, 0.66);
    arms = 1 - ease((u - 0.44) / 0.24);
    robe = 1 - ease((u - 0.5) / 0.42);
    cowl = 1 - ease((u - 0.62) / 0.32);
    lift = 1 - ease((u - 0.3) / 0.66);
    pour = swell(u, 0.16, 0.5, 0.95, 1.2);
    hang = u > 0.94;
    drop = ease((u - 0.85) / 0.13);
  } else if (s.kind === SETTLING) {
    // Its arms fold in and its head goes down; it sinks, the robe spreading on the floor, and the last of it is drawn in under the lantern.
    const u = s.kindTime / SETTLE_TICKS;
    unfurl = 1 - ease(u / 0.36);
    arms = 1 - ease((u - 0.3) / 0.28);
    lift = 1 - ease((u - 0.12) / 0.72);
    robe = 1 - ease((u - 0.62) / 0.3);
    cowl = 1 - ease((u - 0.68) / 0.31);
    bow = swell(u, 0, 0.36, 0.6, 0.9);
    pool = swell(u, 0.18, 0.56, 0.7, 0.94);
  }
  const live = Math.min(lift, 1) * Math.min(robe, 1) * (s.death > 0 ? Math.max(0, 1 - s.death / 4) : 1);

  // ---- hovering ----
  const walk = Math.min(1, s.walkSpeed * 2.2) * live, aggro = s.aggro * live;
  // Two slow waves out of step, so it never quite repeats.
  const waft = (Math.sin(t * 1.7) * 0.9 + Math.sin(t * 0.73 + 1) * 0.5) * live, breath = Math.sin(t * 1.7 - 0.7) * live;
  const sway = Math.sin(t * 0.9) * live, glide = Math.sin(s.walkPos * 0.35) * walk;
  let hover = 1.2 * live + waft, lean = 5 + walk * 13 + aggro * 7 + breath * 1.2, roll = sway * 1.5 + glide * 3.5, twist = glide * 4, ahead = 0;
  let headX = -5 + s.headPitch * 0.7 - walk * 9 - aggro * 5 + breath * 1.5, headY = clamp(s.headYaw, -55, 55);
  // Now and then its head tips slowly to one side and back, as if listening.
  let headZ = sway * 2 + Math.sin(t * 0.31) * 13 * ease(Math.abs(Math.sin(t * 0.31)) * 2.6 - 1.4) * (1 - aggro) * live - glide * 3;

  // ---- the arms: carried bent in front of it, hands hanging; hunting, they come up and reach. Degrees, forward negative, for the right (R) and the left (L). ----
  const wave = Math.sin(t * 1.7 - 1.2) * live, waveL = Math.sin(t * 1.7 - 1.9) * live;
  let armR = -14 + wave * 3 + walk * 18 * (1 - aggro) - aggro * 62 + glide * 7, armL = -14 + waveL * 3 + walk * 18 * (1 - aggro) - aggro * 52 - glide * 7;
  let outR = 9 + breath * 2 + aggro * 5, outL = 9 + breath * 2 + aggro * 5;
  let foreR = -58 + wave * 5 + walk * 26 * (1 - aggro) + aggro * 28, foreL = -58 + waveL * 5 + walk * 26 * (1 - aggro) + aggro * 16;
  let handR = 46 - wave * 7 - walk * 20 * (1 - aggro) - aggro * 62, handL = 46 - waveL * 7 - walk * 20 * (1 - aggro) - aggro * 62;
  // How far the fingers are hooked in towards the palm (degrees a joint), and spread.
  let curl = 20 + aggro * 12, splay = 5 + aggro * 9;

  // ---- the robe: how far it trails (degrees a length), and how hard the ripple runs down it ----
  let trail = walk * 14 + aggro * 2, ripple = 3.5 + walk * 3, whip = 0, flare = 0;

  // ---- the claw: it rears up with both arms wide, holds a moment, and tears down and across, the right a moment before the left ----
  if (s.slash >= 0) {
    const q = s.slash, rear = ease(q / (SLASH_HIT - 2)), back = ease((q - SLASH_HIT - 2) / (SLASH_TICKS - SLASH_HIT - 2));
    const cutR = ease((q - SLASH_HIT + 2) / 2.4), cutL = ease((q - SLASH_HIT + 1.2) / 2.4), cut = (cutR + cutL) / 2;
    const claw = (rest, up, down, c) => lerp(lerp(lerp(rest, up, rear), down, c), rest, back);
    armR = claw(armR, -158, -34, cutR); armL = claw(armL, -158, -40, cutL);
    // (Over its head, a negative angle is the one that leans outwards.)
    outR = claw(outR, -36, -26, cutR); outL = claw(outL, -36, -26, cutL);
    foreR = claw(foreR, -48, -14, cutR); foreL = claw(foreL, -48, -14, cutL);
    handR = claw(handR, -38, 12, cutR); handL = claw(handL, -38, 12, cutL);
    curl = claw(curl, 16, 30, cut); splay = claw(splay, 20, 6, cut);
    lean = claw(lean, -13, 27, cut); headX = claw(headX, 12, -20, cut); headZ *= 1 - rear;
    hover = claw(hover, hover + 3, hover - 1.5, cut); ahead = claw(0, -2, 5, cut);
    twist = claw(twist, 0, 0, cut) + 11 * Math.sin(clamp((q - SLASH_HIT + 2) / 4) * Math.PI);
    // The robe swings forward under it as it rears, and is flung out behind by the lunge.
    trail = claw(trail, -7, 15, ease((q - SLASH_HIT + 1) / 3)); whip = 7 * Math.sin((q - SLASH_HIT) * 0.9) * back * (1 - back) * 4;
  }
  // ---- hit: thrown back, arms flung open ----
  if (s.hurt > 0) {
    const h = s.hurt * s.hurt * live;
    lean -= 20 * h; headX -= 16 * h; headZ += 12 * h; ahead -= 2.5 * h;
    outR += 24 * h; outL += 24 * h; foreR += 22 * h; foreL += 22 * h; splay += 12 * h; trail -= 9 * h; flare += 0.12 * h;
  }

  // ---- coming out, going back in ----
  const fold = 1 - unfurl;
  // Tucked: arms crossed over its chest, elbows shut, fingers closed.
  armR = lerp(armR, -26, fold); armL = lerp(armL, -20, fold); foreR = lerp(foreR, -98, fold); foreL = lerp(foreL, -104, fold);
  outR = lerp(outR, -24, fold); outL = lerp(outL, -24, fold); handR = lerp(handR, 40, fold); handL = lerp(handL, 40, fold); curl = lerp(curl, 55, clamp(fold));
  headX += 34 * bow; lean += 9 * bow;
  if (reach > 0) {
    armR = lerp(armR, -168, reach); armL = lerp(armL, -168, reach); foreR = lerp(foreR, -10, reach); foreL = lerp(foreL, -10, reach);
    outR = lerp(outR, -20, reach); outL = lerp(outL, -20, reach); handR = lerp(handR, -8, reach); handL = lerp(handL, -8, reach); splay += 10 * reach; curl *= 1 - reach;
    headX = lerp(headX, -30, reach); lean = lerp(lean, -4, reach);
  }
  let dead = 0, fall = 0;
  if (s.death > 0) {
    // It throws its head back and its arms wide; then nothing holds the cloak up any more, and it drops round the lantern.
    const q = s.death, gasp = swell(q, 0, 4, 6, 12);
    dead = ease(q / 4); fall = clamp((q - 5) / 9); fall *= fall;
    lean = lerp(lean, -14 * gasp + 4 * fall, dead); headX = lerp(headX, -26 * gasp + 38 * fall, dead); headZ = lerp(headZ, 9 * fall, dead);
    armR = lerp(armR, -70 * gasp - 10 - 62 * fall, dead); armL = lerp(armL, -64 * gasp - 10 - 66 * fall, dead); outR = lerp(outR, 62 * gasp + 26 * fall, dead); outL = lerp(outL, 62 * gasp + 26 * fall, dead);
    foreR = lerp(foreR, -20, dead); foreL = lerp(foreL, -20, dead); handR = lerp(handR, -20 * gasp + 30 * fall, dead); handL = lerp(handL, -20 * gasp + 30 * fall, dead);
    curl = lerp(curl, 8, dead); splay = lerp(splay, 16 * gasp + 4, dead); hover += 2.5 * gasp * (1 - fall); pool = fall; trail *= 1 - dead;
  }
  // Nothing may be turned while only the lantern is left: it stands straight, as the block does.
  const turned = Math.min(1, Math.min(lift, cowl) * 3);
  lean *= turned; roll *= turned; twist *= turned; headX *= turned; headY *= turned; headZ *= turned;

  // ---- the figure: its body hangs at its chest's height, or low enough that the lantern in its hood stands on the floor ----
  const high = lerp(lerp(-NECK, CHEST, lift), 4, fall) + hover;
  // No robe below the floor: there is none until there is room under the neck for it.
  if (s.kind !== RISING) robe *= ease((high + NECK - 1) / 7);
  const lampOff = lerp(0, LAMP_HEIGHT * LAMP_SMALL - HOOK, Math.min(1, lift)) + drop;
  P.all.x = 0; P.all.y = 24; P.all.z = 0;
  P.body.y = -high; P.body.z = -ahead;
  P.body.xRot = rad(lean); P.body.yRot = rad(twist); P.body.zRot = rad(roll);
  // Every piece grows from the neck, so the hood never parts from the rest.
  scale(P.chest, robe); P.chest.y = -NECK * (1 - robe);
  // ---- the hood, and the lantern swinging from its hook a little behind every move ----
  P.hood.xRot = rad(headX - lean * 0.6); P.hood.yRot = rad(headY); P.hood.zRot = rad(headZ);
  scale(P.cowl, lerp(0.3, 1, cowl)); P.cowl.visible = cowl > 0.15;
  P.peak.xRot = rad(-6 + breath * 3 + walk * 14 + bow * 22 + trail * 0.6 + whip); P.peak.yRot = rad(-headY * 0.15 - glide * 5);
  P.peak_1.xRot = rad(-10 + Math.sin(t * 1.7 - 1.6) * 5 * live + walk * 22 + bow * 26 + trail + whip * 1.5); P.peak_1.yRot = rad(-headY * 0.2 - glide * 8);
  const lampSize = lerp(1, LAMP_SMALL, Math.min(1, lift));
  P.hook.y = -(LAMP_HEIGHT * lampSize + lampOff); P.hook.z = -0.6 * Math.min(1, lift);
  P.hook.xRot = rad((-headX * 0.35 - lean * 0.25 + Math.sin(t * 2.3) * 3 * live + trail * 0.35 + whip) * turned);
  P.hook.zRot = rad((-headZ * 0.8 - roll + Math.sin(t * 1.9 + 0.6) * 3.5 * live - glide * 6) * turned + shake);
  P.lamp.y = LAMP_HEIGHT * lampSize;
  P.lamp.xScale = P.lamp.yScale = P.lamp.zScale = lampSize;
  P.loop.yRot = P.links.yRot = rad(45);
  // The handle goes as the lantern is taken up into the hood, which has no room for it.
  scale(P.loop, hang ? 0 : 1 - Math.min(1, lift * 2)); P.links.visible = hang;

  // ---- the robe: four lengths, each a beat behind the one above. It is only as long as there is room under it, unless it is being drawn up. ----
  const seat = -NECK + 5 * robe, room = s.kind === RISING ? 1 : clamp((high - seat - 0.6) / (CHEST + 0.4), 0.05, 1.3), wide = (1 + 0.22 * pool + flare) * (1 - 0.3 * pour);
  const length = Math.min(room, 1.25) * (s.kind === RISING ? 1 + 0.3 * pour : 1);
  P.robe_0.visible = robe > 0.02;
  P.robe_0.xScale = P.robe_0.zScale = Math.max(0.02, robe * wide); P.robe_0.yScale = Math.max(0.02, Math.min(1, robe * 1.4) * length);
  P.robe_0.y = seat;
  // Upright under a leaning body, but for what trails.
  P.robe_0.xRot = rad((-lean * 0.75 + trail * 0.5 + Math.sin(t * 1.7) * ripple * 0.3 * live) * (1 - pool)); P.robe_0.zRot = rad(-roll * 0.6 + Math.sin(t * 1.1) * 1.5 * live);
  for (let i = 1; i < 4; i++) {
    const r = P['robe_' + i], late = i * 0.85;
    r.xRot = rad((trail + whip + Math.sin(t * 2.1 - late) * ripple * live) * (1 - pool));
    r.zRot = rad((Math.sin(t * 1.4 - late) * ripple * 0.9 * live - Math.sin(s.walkPos * 0.35 - late) * 5 * walk) * (1 - pool));
  }
  for (let i = 0; i < 4; i++) {
    // The rags hang off the corners: two in front, two behind, each to its own time.
    const r = P['rag_' + i], front = i < 2 ? -1 : 1;
    r.xRot = rad(front * 5 + trail * 1.2 + whip + front * 20 * pool + Math.sin(t * 2.4 - i * 1.7) * (4 + walk * 4) * live);
    r.yScale = 1 - 0.7 * pool;
    r.zRot = rad((i % 2 === 0 ? 1 : -1) * (4 + 12 * pool) + Math.sin(t * 1.8 - i * 2.1) * 4 * live);
  }
  // ---- the mantle breathes; the cape hangs down its back, and lifts as it goes ----
  scale(P.mantle, robe);
  P.mantle.yScale *= 1 + breath * 0.03; P.mantle.xRot = rad(-lean * 0.15);
  scale(P.cape, robe);
  P.cape.y = robe - NECK; P.cape.z = 4.2 * robe;
  P.cape.xRot = rad(5 - lean * 0.5 + walk * 9 + trail * 0.35 + whip + pool * 22 + Math.sin(t * 1.7 - 0.8) * 2.5 * live);
  P.cape_1.xRot = rad(-2 + walk * 5 + trail * 0.5 + whip * 1.4 + pool * 30 + Math.sin(t * 1.7 - 1.7) * (4 + walk * 5) * live);
  P.cape_1.zRot = rad(-glide * 5 + Math.sin(t * 1.1 - 1) * 2 * live);

  // ---- arms and fingers ----
  limb(P, 'r', -1, armR - lean * 0.5, outR, foreR, handR, arms, robe);
  limb(P, 'l', 1, armL - lean * 0.5, outL, foreL, handL, arms, robe);
  for (let side = 0; side < 2; side++) for (let i = 0; i < 4; i++) {
    const n = (side === 0 ? 'r' : 'l') + i, thumb = i === 3;
    // They stir one after another, always.
    const stir = Math.sin(t * 2.6 - i * 0.8 - side * 1.3) * (6 + aggro * 5) * live;
    P['finger_' + n].xRot = rad(thumb ? 28 : curl * 0.6 + stir);
    P['finger_' + n].zRot = rad(thumb ? (side === 0 ? -30 : 30) : (1 - i) * splay);
    P['claw_' + n].xRot = rad(thumb ? 14 : curl * 1.3 + stir * 0.8);
  }
}
/** One arm: out is away from the body; side is -1 for its right. */
function limb(P, name, side, arm, out, fore, hand, size, seat) {
  const a = P['arm_' + name];
  scale(a, size);
  a.x = side * 6 * seat; a.y = 1.5 * seat - NECK;
  a.xRot = rad(arm); a.zRot = rad(-side * out);
  P['fore_' + name].xRot = rad(fore);
  P['hand_' + name].xRot = rad(hand);
}
function scale(p, g) { p.visible = g > 0.02; p.xScale = p.yScale = p.zScale = g; }
/** How bright its lantern burns, 0 to 1: it gutters a little always, flares as it strikes, and goes out as it dies. */
function burn(s) {
  const t = s.age / 20, gutter = 0.88 + Math.sin(t * 7.3) * 0.05 + Math.sin(t * 11.9 + 1) * 0.05;
  if (s.death > 0) return Math.max(0, 1 - s.death / 14) * (Math.sin(s.death * 2.1) > -0.3 ? 1 : 0.35);
  return clamp(gutter - s.hurt * 0.5 * Math.abs(Math.sin(s.age * 1.9)) + (s.slash >= 0 ? 0.12 : 0));
}
// ============================================================================================

return { pose, burn, NORMAL, EMERGING, SETTLING, EMERGE_TICKS, SETTLE_TICKS, SLASH_TICKS };
})(),
};
