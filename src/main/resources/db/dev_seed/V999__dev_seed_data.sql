-- V999__dev_seed_data.sql
-- 作用：开发环境测试数据（生产环境不执行）
-- 说明：FSRS-Vocab 项目联调与测试用种子数据，词条具备完整字段（音标、释义、词根词缀、词源、真题例句、搭配、考察数据等）
-- 测试方案：数据与场景设计对齐 docs/TEST_PLAN.md（接口清单、测试场景、种子数据要求）
-- ------------------------------------------------------------

-- ============================================================
-- 1. 样例词书（FSRS-Vocab 开发测试用）
-- ============================================================
INSERT INTO wordbook (id, code, name, level, description)
VALUES
  (1, 'FSRS_CET4_DEV', 'FSRS 词汇 · 四级开发测试', 'CET4', 'FSRS-Vocab 开发环境四级词书，用于 M3/M4 联调与功能测试'),
  (2, 'FSRS_CET6_DEV', 'FSRS 词汇 · 六级开发测试', 'CET6', 'FSRS-Vocab 开发环境六级词书，用于复习与统计测试');

-- ============================================================
-- 2. 词典单词（真实词条，字段完整：音标/释义/词根词缀/词源/真题例句/搭配/考察数据）
-- ============================================================

INSERT INTO dict_word (
  wordbook_id, seq_no, word, level,
  phonetic_uk, phonetic_us, audio_uk, audio_us,
  core_meaning, exam_meaning, full_meaning,
  morpheme, etymology_story,
  exam_frequency, exam_examples, extra_examples,
  inflections, deriv_syn_ant, collocations,
  exam_context_data, exam_inflection_data, exam_collocation_data
) VALUES
-- CET4 词书：abandon
(1, 1, 'abandon', 'CET4',
 '[əˈbændən]', '[əˈbændən]', NULL, NULL,
 '放弃；抛弃；遗弃',
 'v. 放弃；抛弃；遗弃（计划、信仰等） n. 放任；狂热',
 'v. to leave sb/sth permanently; to give up an idea or way of life. n. careless freedom or enjoyment.',
 'a-(去) + bandon(控制) → 脱离控制 → 放弃',
 '来自古法语 abandoner，原义为「置于某人权力之下」；后引申为「放弃控制」即「放弃、遗弃」。',
 'High',
 'He decided to abandon the plan. | The crew abandoned the sinking ship.',
 'She abandoned her career to raise a family. | They had to abandon the match because of rain.',
 'abandons; abandoned; abandoning',
 '同义：give up, forsake, desert, quit 反义：keep, retain 派生：abandonment n.',
 'abandon hope 放弃希望; abandon oneself to 沉溺于; abandon a plan/project 放弃计划/项目',
 '{"items":[{"year":2021,"source":"CET4阅读","context":"Many people ___ their homes during the flood.","key":"abandoned"}]}',
 '{"items":[{"form":"past","word":"abandoned"},{"form":"present_participle","word":"abandoning"}]}',
 '{"items":[{"phrase":"abandon hope","freq":2},{"phrase":"abandon the plan","freq":1}]}'),

-- benefit
(1, 2, 'benefit', 'CET4',
 '[ˈbenɪfɪt]', '[ˈbenəfɪt]', NULL, NULL,
 '好处；利益；救济金',
 'n. 益处；救济金；保险金 v. 使受益；得益',
 'n. an advantage; money provided by the government. v. to be helped by sth or to help sb.',
 'bene-(好) + fit(做) → 做好事 → 利益',
 '源自拉丁语 bene facere（做好事）。bene- 表「好」，-fit 与 do 同源，引申为「好处、受益」。',
 'High',
 'Exercise benefits your health. | The new policy will benefit millions of workers.',
 'We all benefit from better education. | unemployment benefit 失业救济金',
 'benefits; benefited/benefited; benefiting/benefiting',
 '同义：advantage, profit, gain 反义：harm, disadvantage 派生：beneficial adj.; beneficiary n.',
 'benefit from 从…受益; for the benefit of 为了…的利益; give sb the benefit of the doubt 姑且相信',
 '{"items":[{"year":2020,"source":"CET4阅读","context":"Both sides can ___ from the agreement.","key":"benefit"}]}',
 '{"items":[{"form":"past","word":"benefited"},{"form":"noun","word":"benefit"}]}',
 '{"items":[{"phrase":"benefit from","freq":5},{"phrase":"for the benefit of","freq":2}]}'),

-- candidate
(1, 3, 'candidate', 'CET4',
 '[ˈkændɪdeɪt]', '[ˈkændɪdeɪt]', NULL, NULL,
 '候选人；应试者',
 'n. 候选人；申请求职者；应试者',
 'n. a person who is trying to be elected or is applying for a job; a person taking an exam.',
 'candid(白色) + -ate(人) → 穿白袍者 → 候选人',
 '古罗马候选人穿白袍(candidus)以表清白，candidate 即「穿白袍的人」，后指「候选人、应试者」。',
 'Mid',
 'She is a strong candidate for the position. | There were over 200 candidates for the job.',
 'All candidates must submit their applications by Friday. | presidential candidate 总统候选人',
 'candidates',
 '同义：applicant, nominee, contender 派生：candidacy n.',
 'job candidate 求职者; candidate for …的候选人; run as candidate 作为候选人参选',
 '{"items":[{"year":2019,"source":"CET4阅读","context":"She is the best ___ for the scholarship.","key":"candidate"}]}',
 '{"items":[{"form":"plural","word":"candidates"}]}',
 '{"items":[{"phrase":"candidate for","freq":3},{"phrase":"presidential candidate","freq":1}]}'),

-- deliver
(1, 4, 'deliver', 'CET4',
 '[dɪˈlɪvə(r)]', '[dɪˈlɪvər]', NULL, NULL,
 '递送；发表；接生',
 'v. 递送；发表（演讲）；接生；履行',
 'v. to take letters or goods to sb; to give a speech; to help a woman give birth; to do what you promised.',
 'de-(完全) + liver(自由) → 使自由放出 → 递送',
 '来自拉丁语 deliberare（解放、释放），后引申为「把东西送出去」即「递送、发表」。',
 'High',
 'The company delivers packages daily. | She delivered a powerful speech at the conference.',
 'The mail was delivered this morning. | deliver a baby 接生',
 'delivers; delivered; delivering',
 '同义：hand over, present, give 派生：delivery n.; deliverer n.',
 'deliver a speech 发表演讲; deliver the goods 交货; deliver on 履行（承诺）',
 '{"items":[{"year":2021,"source":"CET4听力","context":"When will the package be ___?","key":"delivered"}]}',
 '{"items":[{"form":"past","word":"delivered"},{"form":"noun","word":"delivery"}]}',
 '{"items":[{"phrase":"deliver a speech","freq":4},{"phrase":"deliver the goods","freq":2}]}'),

-- efficient
(1, 5, 'efficient', 'CET4',
 '[ɪˈfɪʃnt]', '[ɪˈfɪʃnt]', NULL, NULL,
 '高效的；有能力的',
 'adj. 效率高的；有成效的',
 'adj. doing sth well with no waste of time, money or energy.',
 'ef-(出) + fic(做) + -ient(…的) → 做出成效的 → 高效的',
 '来自拉丁语 efficere（完成、产生效果）。efficiency 效率，efficient 即「能产生效果的」。',
 'High',
 'An efficient method saves time. | We need a more efficient use of resources.',
 'She is very efficient at organizing events. | energy-efficient 节能的',
 'more efficient; most efficient',
 '同义：effective, productive 反义：inefficient 派生：efficiency n.; efficiently adv.',
 'efficient system 高效系统; efficient use of 有效利用; cost-efficient 成本效益高的',
 '{"items":[{"year":2020,"source":"CET4阅读","context":"The new machine is more ___ than the old one.","key":"efficient"}]}',
 '{"items":[{"form":"comparative","word":"more efficient"},{"form":"superlative","word":"most efficient"}]}',
 '{"items":[{"phrase":"efficient use of","freq":3},{"phrase":"energy-efficient","freq":2}]}'),

-- achieve
(1, 6, 'achieve', 'CET4',
 '[əˈtʃiːv]', '[əˈtʃiːv]', NULL, NULL,
 '达到；完成；实现',
 'v. 实现（目标）；完成；获得（成功）',
 'v. to succeed in reaching a goal or standard; to complete sth successfully.',
 'a-(加强) + chief(头) → 到顶 → 完成',
 '来自古法语 achever，源自拉丁语 ad caput（到头顶），引申为「完成、达到」。',
 'High',
 'She achieved her goal of becoming a doctor. | The team achieved victory in the final.',
 'We have achieved great progress this year. | achieve success 获得成功',
 'achieves; achieved; achieving',
 '同义：accomplish, attain, reach 派生：achievement n.; achievable adj.',
 'achieve a goal 实现目标; achieve success 获得成功; achieve one''s dream 实现梦想',
 '{"items":[{"year":2019,"source":"CET4写作","context":"Only through hard work can we ___ our dreams.","key":"achieve"}]}',
 '{"items":[{"form":"past","word":"achieved"},{"form":"noun","word":"achievement"}]}',
 '{"items":[{"phrase":"achieve a goal","freq":4},{"phrase":"achieve success","freq":3}]}'),

-- challenge
(1, 7, 'challenge', 'CET4',
 '[ˈtʃælɪndʒ]', '[ˈtʃælɪndʒ]', NULL, NULL,
 '挑战；质疑；艰巨任务',
 'n. 挑战；质疑 v. 向…挑战；质疑',
 'n. a difficult task; an invitation to compete. v. to question; to invite sb to compete.',
 '来自古法语 chalonge，原指「指控、争议」，后引申为「挑战、质疑」。',
 '词源与「指控、争议」相关，后用于指「向权威或困难发起挑战」。',
 'High',
 'Finding a cure is one of the biggest challenges facing scientists. | She challenged the decision in court.',
 'I challenge you to a game of chess. | face a challenge 面对挑战',
 'challenges; challenged; challenging',
 '同义：confront, question, dare 反义：accept 派生：challenging adj.; challenger n.',
 'accept a challenge 接受挑战; challenge sb to do 向某人挑战做; meet the challenge 迎接挑战',
 '{"items":[{"year":2021,"source":"CET4阅读","context":"Climate change poses a major ___ to humanity.","key":"challenge"}]}',
 '{"items":[{"form":"past","word":"challenged"},{"form":"adjective","word":"challenging"}]}',
 '{"items":[{"phrase":"face a challenge","freq":3},{"phrase":"accept a challenge","freq":2}]}'),

-- consider
(1, 8, 'consider', 'CET4',
 '[kənˈsɪdə(r)]', '[kənˈsɪdər]', NULL, NULL,
 '考虑；认为；体谅',
 'v. 考虑；认为；体谅',
 'v. to think about sth carefully; to have an opinion; to think about sb''s feelings.',
 'con-(一起) + sider(星) → 一起观星 → 细想',
 '拉丁语 considerare 原义「观察星辰」，古人借观星慎重决策，故引申为「考虑、细想」。',
 'High',
 'We need to consider all the options. | She is considered one of the best writers.',
 'Please consider the feelings of others. | consider doing sth 考虑做某事',
 'considers; considered; considering',
 '同义：think about, regard, contemplate 派生：consideration n.; considerable adj.; considerate adj.',
 'consider doing 考虑做; consider sb/sth as 把…视为; take sth into consideration 考虑某事',
 '{"items":[{"year":2020,"source":"CET4阅读","context":"Before making a decision, we should ___ all factors.","key":"consider"}]}',
 '{"items":[{"form":"past","word":"considered"},{"form":"noun","word":"consideration"}]}',
 '{"items":[{"phrase":"consider doing","freq":5},{"phrase":"take into consideration","freq":3}]}'),

-- environment
(1, 9, 'environment', 'CET4',
 '[ɪnˈvaɪrənmənt]', '[ɪnˈvaɪrənmənt]', NULL, NULL,
 '环境；周围状况',
 'n. 环境；自然环境；周围状况',
 'n. the natural world; the conditions in which people live or work.',
 'en-(进入) + viron(环绕) + -ment → 被环绕之物 → 环境',
 '来自法语 environnement（环绕），指「被环绕的周围状况」，后泛指环境。',
 'High',
 'We must protect the environment. | Children need a stable home environment.',
 'working environment 工作环境; environmental protection 环境保护',
 'environments',
 '同义：surroundings, setting, habitat 派生：environmental adj.; environmentalist n.',
 'protect the environment 保护环境; working environment 工作环境; natural environment 自然环境',
 '{"items":[{"year":2021,"source":"CET4阅读","context":"Pollution is damaging the ___.","key":"environment"}]}',
 '{"items":[{"form":"plural","word":"environments"},{"form":"adjective","word":"environmental"}]}',
 '{"items":[{"phrase":"protect the environment","freq":4},{"phrase":"working environment","freq":2}]}'),

-- individual
(1, 10, 'individual', 'CET4',
 '[ˌɪndɪˈvɪdʒuəl]', '[ˌɪndɪˈvɪdʒuəl]', NULL, NULL,
 '个人的；个别的；个人',
 'adj. 个人的；个别的 n. 个人；个体',
 'adj. of or for one person; single. n. one person, not a group.',
 'in-(不) + divid(分) + -ual → 不可再分的 → 个体',
 '来自拉丁语 individuus（不可分的），指「不能再分割的单位」，即「个人、个体」。',
 'High',
 'Each individual has the right to vote. | We need to consider individual differences.',
 'individual responsibility 个人责任; individual style 个人风格',
 'individuals',
 '同义：personal, single, person 反义：collective 派生：individualism n.; individually adv.',
 'individual difference 个体差异; as an individual 作为个人; individual rights 个人权利',
 '{"items":[{"year":2019,"source":"CET4阅读","context":"Every ___ has the right to freedom.","key":"individual"}]}',
 '{"items":[{"form":"plural","word":"individuals"},{"form":"adverb","word":"individually"}]}',
 '{"items":[{"phrase":"individual difference","freq":2},{"phrase":"as an individual","freq":1}]}'),

-- CET6 词书：consequently
(2, 1, 'consequently', 'CET6',
 '[ˈkɒnsɪkwəntli]', '[ˈkɑːnsɪkwəntli]', NULL, NULL,
 '因此；所以',
 'adv. 因此；所以；结果',
 'adv. as a result; therefore.',
 'con-(一起) + sequ(跟随) + -ent + -ly → 随之而来地 → 因此',
 '来自 consequent（随之而来的）+ -ly。consequence 结果，consequently 即「作为结果地」。',
 'Mid',
 'He was injured and consequently missed the game. | The project was delayed; consequently, costs rose.',
 'She did not study. Consequently, she failed the exam.',
 NULL,
 '同义：therefore, thus, hence, as a result 派生：consequent adj.; consequence n.',
 'consequently 常置于句首，后接逗号；或置于句中表因果关系',
 '{"items":[{"year":2020,"source":"CET6阅读","context":"The road was closed. ___, we had to take a detour.","key":"Consequently"}]}',
 NULL,
 NULL),

-- deteriorate
(2, 2, 'deteriorate', 'CET6',
 '[dɪˈtɪəriəreɪt]', '[dɪˈtɪriəreɪt]', NULL, NULL,
 '恶化；退化',
 'v. 恶化；变坏；退化',
 'v. to become worse in quality or condition.',
 'deterior(更坏的) + -ate(动词) → 变坏',
 '来自拉丁语 deterior（更坏的），与 worse 同源，deteriorate 即「使变得更坏」。',
 'Mid',
 'His health began to deteriorate. | Relations between the two countries have deteriorated.',
 'The situation deteriorated rapidly. | deteriorating conditions 恶化的条件',
 'deteriorates; deteriorated; deteriorating',
 '同义：worsen, decline, degenerate 反义：improve 派生：deterioration n.',
 'deteriorate rapidly 迅速恶化; deteriorate into 恶化成; deteriorating relations 恶化的关系',
 '{"items":[{"year":2021,"source":"CET6阅读","context":"Without treatment, his condition could ___.","key":"deteriorate"}]}',
 '{"items":[{"form":"past","word":"deteriorated"},{"form":"noun","word":"deterioration"}]}',
 '{"items":[{"phrase":"deteriorate rapidly","freq":2},{"phrase":"deteriorating relations","freq":1}]}'),

-- inevitable
(2, 3, 'inevitable', 'CET6',
 '[ɪnˈevɪtəbl]', '[ɪnˈevɪtəbl]', NULL, NULL,
 '不可避免的；必然的',
 'adj. 不可避免的；必然发生的',
 'adj. that cannot be avoided; certain to happen.',
 'in-(不) + evit(避免) + -able(可…的) → 不可避免的',
 '来自拉丁语 inevitabilis。in- 表否定，evitare 表避免，即「无法避免的」。',
 'High',
 'Change is inevitable. | It was inevitable that they would meet again.',
 'an inevitable result 必然结果; the inevitable 不可避免的事',
 'inevitably adv.',
 '同义：unavoidable, certain, inescapable 反义：avoidable 派生：inevitably adv.; inevitability n.',
 'inevitable result 必然结果; it is inevitable that …是不可避免的',
 '{"items":[{"year":2019,"source":"CET6阅读","context":"Conflict seems ___ in such a situation.","key":"inevitable"}]}',
 NULL,
 '{"items":[{"phrase":"inevitable result","freq":2}]}'),

-- phenomenon
(2, 4, 'phenomenon', 'CET6',
 '[fɪˈnɒmɪnən]', '[fɪˈnɑːmɪnən]', NULL, NULL,
 '现象；非凡的人或事',
 'n. 现象；非凡的人（或事物）',
 'n. a fact or situation that is observed to exist; a remarkable person or thing.',
 'phenomen(显现) + -on → 显现出来的东西 → 现象',
 '来自希腊语 phainomenon（显现出来的事物），哲学上指「可被观察到的现象」。',
 'Mid',
 'Global warming is a natural phenomenon. | The child was a phenomenon at the piano.',
 'social phenomenon 社会现象; phenomena (复数)',
 'phenomena (复数); phenomenons (少见)',
 '同义：occurrence, event, wonder 派生：phenomenal adj.; phenomenally adv.',
 'natural phenomenon 自然现象; social phenomenon 社会现象; rare phenomenon 罕见现象',
 '{"items":[{"year":2020,"source":"CET6阅读","context":"This ___ has been observed in many countries.","key":"phenomenon"}]}',
 '{"items":[{"form":"plural","word":"phenomena"}]}',
 '{"items":[{"phrase":"natural phenomenon","freq":3},{"phrase":"social phenomenon","freq":2}]}'),

-- substantial
(2, 5, 'substantial', 'CET6',
 '[səbˈstænʃl]', '[səbˈstænʃl]', NULL, NULL,
 '大量的；实质的；坚固的',
 'adj. 大量的；实质的；坚固的；重要的',
 'adj. large in amount or value; real; solid; important.',
 'sub-(下) + stant(站立) + -ial → 站在下面的 → 实质的',
 '来自拉丁语 substantia（实体、本质）。substantial 即「有实体的、大量的、实质的」。',
 'High',
 'They have made substantial progress. | The building is substantial and well-built.',
 'substantial amount 大量; substantial evidence 实质证据',
 'substantially adv.',
 '同义：considerable, significant, solid 反义：insubstantial 派生：substantially adv.; substance n.',
 'substantial progress 重大进展; substantial amount 大量; substantial evidence 实质证据',
 '{"items":[{"year":2021,"source":"CET6阅读","context":"The project received ___ funding from the government.","key":"substantial"}]}',
 NULL,
 '{"items":[{"phrase":"substantial progress","freq":3},{"phrase":"substantial amount","freq":2}]}'),

-- CET4 词书扩展（seq 11-51，共 41 词）
(1,11,'ability','CET4','[əˈbɪləti]','[əˈbɪləti]',NULL,NULL,'能力；才能','n. 能力；才能','n. the fact that sb/sth is able to do sth.','abil(能)+-ity → 能力','源自拉丁语 habilitas。','High','She has the ability to succeed. | He showed great ability in math.',NULL,'abilities','同义：capability; capacity 派生：able adj.; enable v.',NULL,NULL,NULL,NULL),
(1,12,'absorb','CET4','[əbˈzɔːb]','[əbˈzɔːrb]',NULL,NULL,'吸收；使全神贯注','v. 吸收；使全神贯注','v. to take in liquid; heat; etc.; to take up all attention.','ab-(加强)+sorb(吸) → 吸收','源自拉丁语 absorbere。','High','Plants absorb water through their roots. | He was absorbed in his book.',NULL,'absorbs; absorbed; absorbing','同义：soak up; take in 派生：absorption n.; absorbent adj.',NULL,NULL,NULL,NULL),
(1,13,'abstract','CET4','[ˈæbstrækt]','[ˈæbstrækt]',NULL,NULL,'抽象的；摘要','adj. 抽象的 n. 摘要','adj. existing in thought only. n. a summary.','abs-(离开)+tract(拉) → 抽离 → 抽象','源自拉丁语 abstrahere。','Mid','Abstract art does not represent real objects. | Please write an abstract of the paper.',NULL,'abstracts; abstracted; abstracting','同义：theoretical 反义：concrete 派生：abstraction n.',NULL,NULL,NULL,NULL),
(1,14,'academic','CET4','[ˌækəˈdemɪk]','[ˌækəˈdemɪk]',NULL,NULL,'学术的；学院的','adj. 学术的；学院的','adj. connected with education, especially in a university.','academ(学院)+-ic → 学院的','源自希腊语 Akademia（柏拉图学园）。','High','Academic achievement is important. | She has an academic degree.',NULL,NULL,'同义：scholarly 派生：academy n.; academically adv.',NULL,NULL,NULL,NULL),
(1,15,'accept','CET4','[əkˈsept]','[əkˈsept]',NULL,NULL,'接受；同意','v. 接受；同意','v. to take or receive; to agree to.','ac-(去)+cept(拿) → 拿去 → 接受','源自拉丁语 acceptare。','High','I accept your apology. | She accepted the job offer.',NULL,'accepts; accepted; accepting','同义：receive; agree 反义：refuse 派生：acceptance n.; acceptable adj.',NULL,NULL,NULL,NULL),
(1,16,'access','CET4','[ˈækses]','[ˈækses]',NULL,NULL,'通道；接近；访问','n. 通道；接近 v. 访问','n. a way of entering; the right to use. v. to obtain or retrieve.','ac-(去)+cess(走) → 走近 → 通道','源自拉丁语 accessus。','High','Students have access to the library. | You can access the file online.',NULL,'accesses; accessed; accessing','同义：entry; approach 派生：accessible adj.; accessibility n.',NULL,NULL,NULL,NULL),
(1,17,'accident','CET4','[ˈæksɪdənt]','[ˈæksɪdənt]',NULL,NULL,'事故；意外','n. 事故；意外','n. something that happens by chance; an unfortunate event.','ac-(到)+cid(落)+-ent → 落到身上 → 意外','源自拉丁语 accidere。','High','He was injured in a car accident. | It happened by accident.',NULL,'accidents','同义：mishap; incident 派生：accidental adj.; accidentally adv.',NULL,NULL,NULL,NULL),
(1,18,'accompany','CET4','[əˈkʌmpəni]','[əˈkʌmpəni]',NULL,NULL,'陪伴；伴随','v. 陪伴；伴随；为…伴奏','v. to go with sb; to play music while sb sings.','ac-(加强)+company(伙伴) → 陪伴','源自古法语 acompaignier。','Mid','She accompanied him to the station. | The singer was accompanied on the piano.',NULL,'accompanies; accompanied; accompanying','同义：escort; go with 派生：accompaniment n.; accompanist n.',NULL,NULL,NULL,NULL),
(1,19,'account','CET4','[əˈkaʊnt]','[əˈkaʊnt]',NULL,NULL,'账户；叙述；说明','n. 账户；叙述 v. 说明','n. a description; a record of money. v. to explain.','ac-(加强)+count(数) → 数清楚 → 账户','源自拉丁语 computare。','High','Please open a bank account. | He gave a detailed account of the event.',NULL,'accounts; accounted; accounting','同义：description; report 派生：accountant n.; accountable adj.',NULL,NULL,NULL,NULL),
(1,20,'accurate','CET4','[ˈækjərət]','[ˈækjərət]',NULL,NULL,'准确的；精确的','adj. 准确的；精确的','adj. correct in every detail; exact.','ac-(加强)+cur( care 关心)+-ate → 非常小心 → 准确','源自拉丁语 accuratus。','High','The report was accurate. | We need accurate measurements.',NULL,NULL,'同义：precise; exact 反义：inaccurate 派生：accuracy n.; accurately adv.',NULL,NULL,NULL,NULL),
(1,21,'accuse','CET4','[əˈkjuːz]','[əˈkjuːz]',NULL,NULL,'指责；控告','v. 指责；控告','v. to say that sb has done sth wrong.','ac-(向)+cuse(理由) → 找理由 against → 控告','源自拉丁语 accusare。','High','He was accused of theft. | She accused him of lying.',NULL,'accuses; accused; accusing','同义：charge; blame 反义：defend 派生：accusation n.; accused n.',NULL,NULL,NULL,NULL),
(1,22,'actual','CET4','[ˈæktʃuəl]','[ˈæktʃuəl]',NULL,NULL,'实际的；真实的','adj. 实际的；真实的','adj. existing in fact; real.','act(做)+-ual → 做出来的 → 实际','源自拉丁语 actualis。','High','What is the actual cost? | The actual result was different.',NULL,NULL,'同义：real; true 反义：theoretical 派生：actually adv.; actuality n.',NULL,NULL,NULL,NULL),
(1,23,'acknowledge','CET4','[əkˈnɒlɪdʒ]','[əkˈnɑːlɪdʒ]',NULL,NULL,'承认；致谢','v. 承认；致谢','v. to admit; to thank.','ac-(加强)+knowledge(知道) → 承认知道','源自中古英语 knowlechen。','Mid','He acknowledged his mistake. | We acknowledge your support.',NULL,'acknowledges; acknowledged; acknowledging','同义：admit; recognize 派生：acknowledgment n.',NULL,NULL,NULL,NULL),
(1,24,'acquire','CET4','[əˈkwaɪə(r)]','[əˈkwaɪər]',NULL,NULL,'获得；学到','v. 获得；学到','v. to gain or obtain.','ac-(加强)+quire(求) → 求得','源自拉丁语 acquirere。','High','She acquired a taste for jazz. | He acquired new skills.',NULL,'acquires; acquired; acquiring','同义：obtain; gain 派生：acquisition n.; acquired adj.',NULL,NULL,NULL,NULL),
(1,25,'active','CET4','[ˈæktɪv]','[ˈæktɪv]',NULL,NULL,'积极的；活跃的','adj. 积极的；活跃的','adj. always busy; involved in activity.','act(做)+-ive → 在做的 → 积极的','源自拉丁语 activus。','High','She is very active in class. | We need an active lifestyle.',NULL,NULL,'同义：energetic; dynamic 反义：passive 派生：activity n.; activate v.',NULL,NULL,NULL,NULL),
(1,26,'adapt','CET4','[əˈdæpt]','[əˈdæpt]',NULL,NULL,'适应；改编','v. 适应；改编','v. to change to suit new conditions.','ad-(去)+apt(适合) → 使适合','源自拉丁语 adaptare。','High','Children adapt quickly to new schools. | The film was adapted from a novel.',NULL,'adapts; adapted; adapting','同义：adjust; modify 派生：adaptation n.; adaptable adj.',NULL,NULL,NULL,NULL),
(1,27,'address','CET4','[əˈdres]','[əˈdres]',NULL,NULL,'地址；演说；处理','n. 地址 v. 演说；处理','n. the place where sb lives. v. to speak to; to deal with.','ad-(向)+dress(指向) → 指向某处 → 地址','源自拉丁语 directus。','High','What is your address? | He addressed the audience. | We must address this problem.',NULL,'addresses; addressed; addressing','同义：speech; deal with 派生：addressee n.',NULL,NULL,NULL,NULL),
(1,28,'adequate','CET4','[ˈædɪkwət]','[ˈædɪkwət]',NULL,NULL,'足够的；适当的','adj. 足够的；适当的','adj. enough; satisfactory.','ad-(去)+equ(相等)+-ate → 达到相等 → 足够','源自拉丁语 adaequatus。','Mid','We have adequate supplies. | The pay was not adequate.',NULL,NULL,'同义：sufficient; enough 反义：inadequate 派生：adequacy n.; adequately adv.',NULL,NULL,NULL,NULL),
(1,29,'adjust','CET4','[əˈdʒʌst]','[əˈdʒʌst]',NULL,NULL,'调整；适应','v. 调整；适应','v. to change slightly; to get used to.','ad-(去)+just(正确) → 使正确','源自拉丁语 adiuxtare。','High','Please adjust the volume. | It took time to adjust to the new job.',NULL,'adjusts; adjusted; adjusting','同义：adapt; modify 派生：adjustment n.; adjustable adj.',NULL,NULL,NULL,NULL),
(1,30,'admire','CET4','[ədˈmaɪə(r)]','[ədˈmaɪər]',NULL,NULL,'钦佩；欣赏','v. 钦佩；欣赏','v. to respect or approve of sb/sth.','ad-(加强)+mire(惊奇) → 令人惊奇 → 钦佩','源自拉丁语 admirari。','High','I admire her courage. | We admired the view.',NULL,'admires; admired; admiring','同义：respect; appreciate 派生：admiration n.; admirable adj.',NULL,NULL,NULL,NULL),
(1,31,'admit','CET4','[ədˈmɪt]','[ədˈmɪt]',NULL,NULL,'承认；准许进入','v. 承认；准许进入','v. to agree that sth is true; to allow to enter.','ad-(去)+mit(送) → 送进去 → 准许','源自拉丁语 admittere。','High','He admitted his fault. | This ticket admits one person.',NULL,'admits; admitted; admitting','同义：confess; allow 反义：deny 派生：admission n.; admissible adj.',NULL,NULL,NULL,NULL),
(1,32,'adopt','CET4','[əˈdɒpt]','[əˈdɑːpt]',NULL,NULL,'采用；收养','v. 采用；收养','v. to take and use; to take a child into your family.','ad-(去)+opt(选择) → 选来用','源自拉丁语 adoptare。','High','The committee adopted the proposal. | They decided to adopt a child.',NULL,'adopts; adopted; adopting','同义：accept; take on 派生：adoption n.; adoptive adj.',NULL,NULL,NULL,NULL),
(1,33,'advance','CET4','[ədˈvɑːns]','[ədˈvæns]',NULL,NULL,'前进；提前','v./n. 前进；提前','v. to move forward. n. progress.','ad-(向)+vance(前) → 向前','源自拉丁语 abante。','High','The army advanced. | Technology has advanced rapidly. | Pay in advance.',NULL,'advances; advanced; advancing','同义：progress; proceed 反义：retreat 派生：advanced adj.; advancement n.',NULL,NULL,NULL,NULL),
(1,34,'advantage','CET4','[ədˈvɑːntɪdʒ]','[ədˈvæntɪdʒ]',NULL,NULL,'优势；好处','n. 优势；好处','n. a condition that helps you; benefit.','ad-(加强)+vant(前)+-age → 在前面 → 优势','源自古法语 avantage。','High','Experience is an advantage. | Take advantage of the opportunity.',NULL,'advantages','同义：benefit; edge 反义：disadvantage 派生：advantageous adj.',NULL,NULL,NULL,NULL),
(1,35,'adventure','CET4','[ədˈventʃə(r)]','[ədˈventʃər]',NULL,NULL,'冒险；奇遇','n. 冒险；奇遇','n. an unusual and exciting experience.','ad-(向)+vent(来)+-ure → 来到（未知）→ 冒险','源自拉丁语 adventura。','Mid','Life is an adventure. | They had many adventures on the trip.',NULL,'adventures','同义：venture; exploit 派生：adventurer n.; adventurous adj.',NULL,NULL,NULL,NULL),
(1,36,'advertise','CET4','[ˈædvətaɪz]','[ˈædvərtaɪz]',NULL,NULL,'做广告；宣传','v. 做广告；宣传','v. to tell the public about a product or event.','ad-(向)+vert(转)+-ise → 转向大众 → 广告','源自拉丁语 advertere。','Mid','They advertised the job in the paper. | The product was heavily advertised.',NULL,'advertises; advertised; advertising','同义：promote; publicize 派生：advertisement n.; advertising n.',NULL,NULL,NULL,NULL),
(1,37,'advice','CET4','[ədˈvaɪs]','[ədˈvaɪs]',NULL,NULL,'建议；忠告','n. 建议；忠告','n. an opinion about what to do.','ad-(向)+vice(看) → 看法 → 建议','源自拉丁语 advisum。','High','I need your advice. | She gave me good advice.',NULL,NULL,'同义：counsel; suggestion 派生：advise v.; advisable adj.',NULL,NULL,NULL,NULL),
(1,38,'affect','CET4','[əˈfekt]','[əˈfekt]',NULL,NULL,'影响；感动','v. 影响；感动','v. to have an effect on; to move emotionally.','af-(向)+fect(做) → 对…做 → 影响','源自拉丁语 afficere。','High','The drought affected the crops. | The news affected her deeply.',NULL,'affects; affected; affecting','同义：influence; impact 派生：affection n.; affected adj.',NULL,NULL,NULL,NULL),
(1,39,'afford','CET4','[əˈfɔːd]','[əˈfɔːrd]',NULL,NULL,'买得起；承担得起','v. 买得起；承担得起','v. to have enough money or time for.','af-(向)+ford(提供) → 能提供','源自古英语 geforthian。','High','We cannot afford a new car. | I cannot afford to waste time.',NULL,'affords; afforded; affording','同义：manage; provide 派生：affordable adj.; affordability n.',NULL,NULL,NULL,NULL),
(1,40,'agency','CET4','[ˈeɪdʒənsi]','[ˈeɪdʒənsi]',NULL,NULL,'代理；机构','n. 代理；机构','n. a business that provides a service; an organization.','ag(做)+-ency → 做事的机构','源自拉丁语 agentia。','Mid','She works for a travel agency. | The government agency handles complaints.',NULL,'agencies','同义：bureau; organization 派生：agent n.',NULL,NULL,NULL,NULL),
(1,41,'agenda','CET4','[əˈdʒendə]','[əˈdʒendə]',NULL,NULL,'议程；日程','n. 议程；日程','n. a list of matters to be discussed.','ag(做)+enda(待做) → 待办事项','源自拉丁语 agenda。','Mid','The next item on the agenda is the budget. | We have a busy agenda today.',NULL,'agendas','同义：schedule; program 派生：agent n.',NULL,NULL,NULL,NULL),
(1,42,'agent','CET4','[ˈeɪdʒənt]','[ˈeɪdʒənt]',NULL,NULL,'代理人；特工','n. 代理人；特工','n. a person who acts for another; a spy.','ag(做)+-ent(人) → 做事的人','源自拉丁语 agens。','High','She is a real estate agent. | The secret agent completed the mission.',NULL,'agents','同义：representative; spy 派生：agency n.; agency n.',NULL,NULL,NULL,NULL),
(1,43,'agree','CET4','[əˈɡriː]','[əˈɡriː]',NULL,NULL,'同意；一致','v. 同意；一致','v. to have the same opinion; to say yes.','a-(向)+gree( pleasing 取悦) → 合意','源自拉丁语 agratare。','High','I agree with you. | We agreed to meet at noon.',NULL,'agrees; agreed; agreeing','同义：consent; concur 反义：disagree 派生：agreement n.; agreeable adj.',NULL,NULL,NULL,NULL),
(1,44,'ahead','CET4','[əˈhed]','[əˈhed]',NULL,NULL,'在前；提前','adv. 在前；提前','adv. in front; in advance.','a-(在)+head(头) → 在头前','古英语。','High','Go straight ahead. | We need to plan ahead.',NULL,NULL,'同义：forward; in front 反义：behind',NULL,NULL,NULL,NULL),
(1,45,'aid','CET4','[eɪd]','[eɪd]',NULL,NULL,'帮助；援助','n./v. 帮助；援助','n. help. v. to help.','来自古法语 aide。',NULL,'High','First aid was given at the scene. | Rich countries aid poor ones.',NULL,'aids; aided; aiding','同义：help; assist 反义：hinder 派生：aide n.',NULL,NULL,NULL,NULL),
(1,46,'aim','CET4','[eɪm]','[eɪm]',NULL,NULL,'目标；瞄准','n. 目标 v. 瞄准；旨在','n. a goal. v. to point at; to intend.','来自古法语 esmer。',NULL,'High','Our aim is to win. | He aimed at the target. | The project aims to help the poor.',NULL,'aims; aimed; aiming','同义：goal; target 派生：aimless adj.; aimlessly adv.',NULL,NULL,NULL,NULL),
(1,47,'alarm','CET4','[əˈlɑːm]','[əˈlɑːrm]',NULL,NULL,'警报；惊恐','n. 警报 v. 使惊恐','n. a warning sound. v. to frighten.','al(全)+arm(武器) → 全副武装 → 警报','源自意大利语 all''arme。','Mid','The fire alarm rang. | Don''t alarm the children.',NULL,'alarms; alarmed; alarming','同义：alert; warning 派生：alarming adj.; alarmed adj.',NULL,NULL,NULL,NULL),
(1,48,'album','CET4','[ˈælbəm]','[ˈælbəm]',NULL,NULL,'相册；专辑','n. 相册；专辑','n. a book for photos; a collection of songs.','来自拉丁语 album（白板）。',NULL,'Mid','She keeps photos in an album. | The band released a new album.',NULL,'albums','同义：record; collection',NULL,NULL,NULL,NULL),
(1,49,'alcohol','CET4','[ˈælkəhɒl]','[ˈælkəhɔːl]',NULL,NULL,'酒精；酒','n. 酒精；酒','n. a colorless liquid in drinks; drinks containing it.','源自阿拉伯语 al-kuhl。',NULL,'High','He does not drink alcohol. | The law limits alcohol sales.',NULL,NULL,'同义：liquor; drink 派生：alcoholic adj./n.; alcoholism n.',NULL,NULL,NULL,NULL),
(1,50,'alert','CET4','[əˈlɜːt]','[əˈlɜːrt]',NULL,NULL,'警觉的；警报','adj. 警觉的 n. 警报','adj. watchful. n. a warning.','来自意大利语 all''erta。',NULL,'Mid','Stay alert while driving. | The alert was issued at noon.',NULL,'alerts; alerted; alerting','同义：watchful; warning 派生：alertness n.',NULL,NULL,NULL,NULL),
(1,51,'alliance','CET4','[əˈlaɪəns]','[əˈlaɪəns]',NULL,NULL,'联盟；联合','n. 联盟；联合','n. a union of countries or groups.','al-(去)+li(绑)+-ance → 绑在一起','源自古法语 aliance。','Mid','The two countries formed an alliance. | The alliance was signed in 2020.',NULL,'alliances','同义：union; partnership 派生：ally v./n.; allied adj.',NULL,NULL,NULL,NULL),

-- CET6 词书扩展（seq 6-51，共 46 词）
(2,6,'ambiguous','CET6','[æmˈbɪɡjuəs]','[æmˈbɪɡjuəs]',NULL,NULL,'含糊的；有歧义的','adj. 含糊的；有歧义的','adj. having more than one meaning; unclear.','ambi-(两)+ig(驱动)+-uous → 两种理解','源自拉丁语 ambiguus。','Mid','The message was ambiguous. | We need to avoid ambiguous wording.',NULL,NULL,'同义：unclear; vague 反义：clear 派生：ambiguity n.; ambiguously adv.',NULL,NULL,NULL,NULL),
(2,7,'amend','CET6','[əˈmend]','[əˈmend]',NULL,NULL,'修正；修订','v. 修正；修订','v. to correct or improve.','a-(加强)+mend(修) → 修正','源自拉丁语 emendare。','Mid','The law was amended. | Please amend the document.',NULL,'amends; amended; amending','同义：revise; correct 派生：amendment n.; amendable adj.',NULL,NULL,NULL,NULL),
(2,8,'analogy','CET6','[əˈnælədʒi]','[əˈnælədʒi]',NULL,NULL,'类比；相似','n. 类比；相似','n. a comparison between two things.','ana-(根据)+log(说)+-y → 按比例说','源自希腊语 analogia。','Mid','He drew an analogy between the brain and a computer. | By analogy with...',NULL,'analogies','同义：comparison; parallel 派生：analogous adj.; analogize v.',NULL,NULL,NULL,NULL),
(2,9,'anticipate','CET6','[ænˈtɪsɪpeɪt]','[ænˈtɪsɪpeɪt]',NULL,NULL,'预期；抢先','v. 预期；抢先','v. to expect; to do before others.','anti-(前)+cip(拿)+-ate → 先拿','源自拉丁语 anticipare。','High','We anticipate a large turnout. | She anticipated his question.',NULL,'anticipates; anticipated; anticipating','同义：expect; foresee 派生：anticipation n.; anticipatory adj.',NULL,NULL,NULL,NULL),
(2,10,'apparatus','CET6','[ˌæpəˈreɪtəs]','[ˌæpəˈrætəs]',NULL,NULL,'器械；机构','n. 器械；机构','n. equipment; an organization.','ap-(加强)+par(准备)+-atus → 准备好的东西','源自拉丁语 apparatus。','Mid','The lab has new apparatus. | The state apparatus was reformed.',NULL,'apparatuses','同义：equipment; device 派生：apparent adj.',NULL,NULL,NULL,NULL),
(2,11,'arbitrary','CET6','[ˈɑːbɪtrəri]','[ˈɑːrbɪtreri]',NULL,NULL,'任意的；武断的','adj. 任意的；武断的','adj. based on chance or opinion, not reason.','arbitr(判断)+-ary → 随意判断','源自拉丁语 arbitrarius。','High','The rule seemed arbitrary. | He made an arbitrary decision.',NULL,NULL,'同义：random; capricious 反义：rational 派生：arbitrarily adv.; arbitrariness n.',NULL,NULL,NULL,NULL),
(2,12,'authentic','CET6','[ɔːˈθentɪk]','[ɔːˈθentɪk]',NULL,NULL,'真实的；正宗的','adj. 真实的；正宗的','adj. genuine; real.','aut(自己)+hent(做)+-ic → 自己做的 → 真','源自希腊语 authentikos。','Mid','This is an authentic painting. | We serve authentic Italian food.',NULL,NULL,'同义：genuine; real 反义：fake 派生：authenticity n.; authenticate v.',NULL,NULL,NULL,NULL),
(2,13,'authority','CET6','[ɔːˈθɒrəti]','[əˈθɔːrəti]',NULL,NULL,'权威；当局','n. 权威；当局','n. the power to give orders; an expert.','author(作者)+-ity → 作者权','源自拉丁语 auctoritas。','High','He has no authority here. | The health authority issued guidelines.',NULL,'authorities','同义：power; expert 派生：authorize v.; authoritative adj.',NULL,NULL,NULL,NULL),
(2,14,'automatic','CET6','[ˌɔːtəˈmætɪk]','[ˌɔːtəˈmætɪk]',NULL,NULL,'自动的','adj. 自动的','adj. working by itself without human control.','auto-(自己)+mat(动)+-ic → 自己动','源自希腊语 automatos。','High','The door has an automatic sensor. | Automatic transmission is common.',NULL,NULL,'同义：mechanical; spontaneous 反义：manual 派生：automate v.; automation n.',NULL,NULL,NULL,NULL),
(2,15,'autonomy','CET6','[ɔːˈtɒnəmi]','[ɔːˈtɑːnəmi]',NULL,NULL,'自治；自主','n. 自治；自主','n. the right to govern oneself.','auto-(自己)+nom(法)+-y → 自己的法','源自希腊语 autonomia。','Mid','The region demanded autonomy. | University autonomy is important.',NULL,NULL,'同义：independence; self-rule 派生：autonomous adj.; autonomously adv.',NULL,NULL,NULL,NULL),
(2,16,'bias','CET6','[ˈbaɪəs]','[ˈbaɪəs]',NULL,NULL,'偏见；偏向','n. 偏见 v. 使有偏见','n. a tendency to prefer one side. v. to influence unfairly.','来自法语 biais。',NULL,'High','The judge had no bias. | The report was biased.',NULL,'biases; biased; biasing','同义：prejudice; partiality 反义：impartiality 派生：biased adj.',NULL,NULL,NULL,NULL),
(2,17,'boundary','CET6','[ˈbaʊndri]','[ˈbaʊndri]',NULL,NULL,'边界；界限','n. 边界；界限','n. a line that marks a limit.','bound(边界)+-ary → 边界','源自 bound。','High','The river forms the boundary. | We need to set boundaries.',NULL,'boundaries','同义：border; limit 派生：bound v./adj.',NULL,NULL,NULL,NULL),
(2,18,'bureaucracy','CET6','[bjʊəˈrɒkrəsi]','[bjʊˈrɑːkrəsi]',NULL,NULL,'官僚制；官僚机构','n. 官僚制；官僚机构','n. a system of government with many rules.','bureau(办公室)+cracy(统治) → 官僚','源自法语 bureaucratie。','Mid','The bureaucracy was slow. | We need to reduce bureaucracy.',NULL,'bureaucracies','同义：administration 派生：bureaucrat n.; bureaucratic adj.',NULL,NULL,NULL,NULL),
(2,19,'capacity','CET6','[kəˈpæsəti]','[kəˈpæsəti]',NULL,NULL,'能力；容量','n. 能力；容量','n. the ability to do sth; the amount that can be held.','cap(拿)+-acity → 能拿多少','源自拉丁语 capacitas。','High','The hall has a capacity of 500. | She has a great capacity for work.',NULL,'capacities','同义：ability; volume 派生：capable adj.; capacious adj.',NULL,NULL,NULL,NULL),
(2,20,'category','CET6','[ˈkætəɡəri]','[ˈkætəɡɔːri]',NULL,NULL,'类别；范畴','n. 类别；范畴','n. a class of things.','来自希腊语 kategoria。',NULL,'High','Books are in different categories. | Which category does it belong to?',NULL,'categories','同义：class; type 派生：categorize v.; categorical adj.',NULL,NULL,NULL,NULL),
(2,21,'cease','CET6','[siːs]','[siːs]',NULL,NULL,'停止','v. 停止','v. to stop.','来自拉丁语 cessare。',NULL,'Mid','The fighting ceased. | Cease fire!',NULL,'ceases; ceased; ceasing','同义：stop; end 反义：continue 派生：ceaseless adj.; cessation n.',NULL,NULL,NULL,NULL),
(2,22,'chronological','CET6','[ˌkrɒnəˈlɒdʒɪkl]','[ˌkrɑːnəˈlɑːdʒɪkl]',NULL,NULL,'按时间顺序的','adj. 按时间顺序的','adj. in order of time.','chron(时间)+-ological → 时间的','源自希腊语 chronos。','Mid','Arrange the events in chronological order. | A chronological list.',NULL,NULL,'同义：sequential 派生：chronology n.; chronologically adv.',NULL,NULL,NULL,NULL),
(2,23,'circumstance','CET6','[ˈsɜːkəmstəns]','[ˈsɜːrkəmstæns]',NULL,NULL,'情况；环境','n. 情况；环境','n. a fact or condition.','circum(周围)+stance(站) → 周围的情况','源自拉丁语 circumstantia。','High','Under the circumstances, we had to leave. | It depends on the circumstances.',NULL,'circumstances','同义：situation; condition 派生：circumstantial adj.',NULL,NULL,NULL,NULL),
(2,24,'coherent','CET6','[kəʊˈhɪərənt]','[kəʊˈhɪrənt]',NULL,NULL,'连贯的；一致的','adj. 连贯的；一致的','adj. logical and consistent.','co-(一起)+her(粘)+-ent → 粘在一起','源自拉丁语 cohaerere。','Mid','She gave a coherent argument. | The plan was not coherent.',NULL,NULL,'同义：logical; consistent 反义：incoherent 派生：coherence n.; coherently adv.',NULL,NULL,NULL,NULL),
(2,25,'collaborate','CET6','[kəˈlæbəreɪt]','[kəˈlæbəreɪt]',NULL,NULL,'合作；勾结','v. 合作；勾结','v. to work together.','col-(一起)+labor(劳动)+-ate → 一起劳动','源自拉丁语 collaborare。','High','We collaborated on the project. | The two companies collaborated.',NULL,'collaborates; collaborated; collaborating','同义：cooperate; work together 派生：collaboration n.; collaborator n.',NULL,NULL,NULL,NULL),
(2,26,'commodity','CET6','[kəˈmɒdəti]','[kəˈmɑːdəti]',NULL,NULL,'商品；日用品','n. 商品；日用品','n. a product that can be bought and sold.','com-(共同)+mod(样式)+-ity → 可交换的货','源自拉丁语 commoditas。','Mid','Oil is a traded commodity. | Basic commodities are cheap.',NULL,'commodities','同义：product; good 派生：commoditize v.',NULL,NULL,NULL,NULL),
(2,27,'compatible','CET6','[kəmˈpætəbl]','[kəmˈpætəbl]',NULL,NULL,'兼容的；合得来的','adj. 兼容的；合得来的','adj. able to exist or work together.','com-(一起)+pat(承受)+-ible → 能一起承受','源自拉丁语 compatibilis。','High','The software is compatible with Windows. | They are not compatible.',NULL,NULL,'同义：consistent; harmonious 反义：incompatible 派生：compatibility n.; compatibly adv.',NULL,NULL,NULL,NULL),
(2,28,'compensate','CET6','[ˈkɒmpenseɪt]','[ˈkɑːmpenseɪt]',NULL,NULL,'补偿；抵消','v. 补偿；抵消','v. to pay for loss or effort.','com-(一起)+pens(称)+-ate → 称平 → 补偿','源自拉丁语 compensare。','High','The company compensated the victims. | Nothing can compensate for the loss.',NULL,'compensates; compensated; compensating','同义：reimburse; make up 派生：compensation n.; compensatory adj.',NULL,NULL,NULL,NULL),
(2,29,'complement','CET6','[ˈkɒmplɪmənt]','[ˈkɑːmplɪmənt]',NULL,NULL,'补充；补足','n./v. 补充；补足','n. something that completes. v. to add to and improve.','com-(完全)+ple(填)+-ment → 填满','源自拉丁语 complementum。','Mid','Wine is a complement to the meal. | The two skills complement each other.',NULL,'complements; complemented; complementing','同义：supplement 反义：contradict 派生：complementary adj.',NULL,NULL,NULL,NULL),
(2,30,'complexity','CET6','[kəmˈpleksəti]','[kəmˈpleksəti]',NULL,NULL,'复杂性','n. 复杂性','n. the state of being complex.','com-(一起)+plex(叠)+-ity → 叠在一起','源自拉丁语 complexitas。','Mid','The complexity of the problem increased. | We underestimated the complexity.',NULL,'complexities','同义：complication 反义：simplicity 派生：complex adj.; complicate v.',NULL,NULL,NULL,NULL),
(2,31,'comprehensive','CET6','[ˌkɒmprɪˈhensɪv]','[ˌkɑːmprɪˈhensɪv]',NULL,NULL,'全面的；综合的','adj. 全面的；综合的','adj. complete; including everything.','com-(完全)+prehen(抓)+-sive → 全抓住','源自拉丁语 comprehensivus。','High','We need a comprehensive plan. | The report was comprehensive.',NULL,NULL,'同义：complete; thorough 反义：partial 派生：comprehend v.; comprehension n.',NULL,NULL,NULL,NULL),
(2,32,'conceive','CET6','[kənˈsiːv]','[kənˈsiːv]',NULL,NULL,'构想；怀孕','v. 构想；怀孕','v. to form an idea; to become pregnant.','con-(一起)+ceive(拿) → 在心中拿住','源自拉丁语 concipere。','Mid','He conceived a new plan. | She conceived last year.',NULL,'conceives; conceived; conceiving','同义：imagine; think of 派生：concept n.; conception n.; conceivable adj.',NULL,NULL,NULL,NULL),
(2,33,'conceptual','CET6','[kənˈseptʃuəl]','[kənˈseptʃuəl]',NULL,NULL,'概念的','adj. 概念的','adj. related to ideas or concepts.','concept(概念)+-ual → 概念的','源自 concept。','Mid','It is a conceptual framework. | Conceptual art.',NULL,NULL,'同义：abstract 派生：concept n.; conceptually adv.',NULL,NULL,NULL,NULL),
(2,34,'consensus','CET6','[kənˈsensəs]','[kənˈsensəs]',NULL,NULL,'共识；一致意见','n. 共识；一致意见','n. general agreement.','con-(一起)+sens(感觉)+-us → 共同感觉','源自拉丁语 consensus。','High','There was a consensus on the plan. | We reached a consensus.',NULL,'consensuses','同义：agreement; accord 反义：disagreement 派生：consent v./n.',NULL,NULL,NULL,NULL),
(2,35,'consequent','CET6','[ˈkɒnsɪkwənt]','[ˈkɑːnsɪkwənt]',NULL,NULL,'随之发生的','adj. 随之发生的','adj. following as a result.','con-(一起)+sequ(跟随)+-ent → 随之','源自拉丁语 consequens。','Mid','The consequent delay was unavoidable. | Consequent changes.',NULL,NULL,'同义：resulting; following 派生：consequence n.; consequently adv.',NULL,NULL,NULL,NULL),
(2,36,'constituent','CET6','[kənˈstɪtʃuənt]','[kənˈstɪtʃuənt]',NULL,NULL,'成分；选民','n. 成分；选民','n. a part of a whole; a voter.','con-(一起)+stitu(立)+-ent → 组成者','源自拉丁语 constituens。','Mid','The main constituent of air is nitrogen. | Members represent their constituents.',NULL,'constituents','同义：component; element 派生：constitute v.; constitution n.',NULL,NULL,NULL,NULL),
(2,37,'contradict','CET6','[ˌkɒntrəˈdɪkt]','[ˌkɑːntrəˈdɪkt]',NULL,NULL,'反驳；与…矛盾','v. 反驳；与…矛盾','v. to say the opposite; to conflict with.','contra-(反)+dict(说) → 反着说','源自拉丁语 contradicere。','High','The witness contradicted himself. | The data contradicts the theory.',NULL,'contradicts; contradicted; contradicting','同义：deny; oppose 反义：agree 派生：contradiction n.; contradictory adj.',NULL,NULL,NULL,NULL),
(2,38,'convene','CET6','[kənˈviːn]','[kənˈviːn]',NULL,NULL,'召集；开会','v. 召集；开会','v. to bring together; to meet.','con-(一起)+vene(来) → 召到一起','源自拉丁语 convenire。','Mid','The committee will convene next week. | Convene a meeting.',NULL,'convenes; convened; convening','同义：assemble; gather 派生：convention n.; convener n.',NULL,NULL,NULL,NULL),
(2,39,'converge','CET6','[kənˈvɜːdʒ]','[kənˈvɜːrdʒ]',NULL,NULL,'汇聚；趋同','v. 汇聚；趋同','v. to come together at a point.','con-(一起)+verg(转)+-e → 转到一起','源自拉丁语 convergere。','Mid','The roads converge at the square. | Our views converged.',NULL,'converges; converged; converging','同义：meet; merge 反义：diverge 派生：convergence n.; convergent adj.',NULL,NULL,NULL,NULL),
(2,40,'conviction','CET6','[kənˈvɪkʃn]','[kənˈvɪkʃn]',NULL,NULL,'定罪；信念','n. 定罪；信念','n. a formal declaration of guilt; a strong belief.','con-(加强)+vict(征服)+-ion → 征服（说服）','源自拉丁语 convictio。','High','He had a previous conviction. | She spoke with conviction.',NULL,'convictions','同义：belief; certainty 派生：convict v./n.; convince v.; convinced adj.',NULL,NULL,NULL,NULL),
(2,41,'coordinate','CET6','[kəʊˈɔːdɪneɪt]','[kəʊˈɔːrdɪneɪt]',NULL,NULL,'协调；坐标','v. 协调 n. 坐标','v. to organize. n. a position.','co-(一起)+ordin(顺序)+-ate → 使同序','源自拉丁语 coordinare。','High','We need to coordinate our efforts. | The x and y coordinates.',NULL,'coordinates; coordinated; coordinating','同义：organize; align 派生：coordination n.; coordinator n.',NULL,NULL,NULL,NULL),
(2,42,'correlate','CET6','[ˈkɒrəleɪt]','[ˈkɔːrəleɪt]',NULL,NULL,'相关；关联','v. 相关；关联','v. to have a mutual relationship.','cor-(一起)+rel(关系)+-ate → 互相关联','源自拉丁语 correlatus。','Mid','Smoking correlates with disease. | The two factors correlate.',NULL,'correlates; correlated; correlating','同义：relate; connect 派生：correlation n.; correlated adj.',NULL,NULL,NULL,NULL),
(2,43,'counterpart','CET6','[ˈkaʊntəpɑːt]','[ˈkaʊntərpɑːrt]',NULL,NULL,'对应的人或物','n. 对应的人或物','n. a person or thing that corresponds to another.','counter-(对应)+part(部分) → 对应部分','复合词。','Mid','The minister met his French counterpart. | The counterpart in the other company.',NULL,'counterparts','同义：equivalent; match 派生：counter- prefix',NULL,NULL,NULL,NULL),
(2,44,'credible','CET6','[ˈkredəbl]','[ˈkredəbl]',NULL,NULL,'可信的','adj. 可信的','adj. able to be believed.','cred(相信)+-ible → 可信的','源自拉丁语 credibilis。','High','The story was not credible. | We need a credible witness.',NULL,NULL,'同义：believable; plausible 反义：incredible 派生：credibility n.; credibly adv.',NULL,NULL,NULL,NULL),
(2,45,'crucial','CET6','[ˈkruːʃl]','[ˈkruːʃl]',NULL,NULL,'关键的','adj. 关键的','adj. very important; decisive.','cruc(十字)+-ial → 十字路口般关键','源自拉丁语 crucialis。','High','Timing is crucial. | This is a crucial decision.',NULL,NULL,'同义：critical; vital 派生：crucially adv.',NULL,NULL,NULL,NULL),
(2,46,'cumulative','CET6','[ˈkjuːmjələtɪv]','[ˈkjuːmjəleɪtɪv]',NULL,NULL,'累积的','adj. 累积的','adj. increasing by successive additions.','cumul(堆)+-ative → 堆积的','源自拉丁语 cumulativus。','Mid','The cumulative effect was significant. | Cumulative interest.',NULL,NULL,'同义：accumulated 派生：cumulate v.; accumulation n.',NULL,NULL,NULL,NULL),
(2,47,'deduce','CET6','[dɪˈdjuːs]','[dɪˈduːs]',NULL,NULL,'推论；演绎','v. 推论；演绎','v. to reach a conclusion by reasoning.','de-(下)+duce(引) → 向下引出结论','源自拉丁语 deducere。','Mid','From the evidence we can deduce that he was there. | Deduce a theorem.',NULL,'deduces; deduced; deducing','同义：infer; conclude 派生：deduction n.; deductive adj.',NULL,NULL,NULL,NULL),
(2,48,'delegate','CET6','[ˈdelɪɡeɪt]','[ˈdelɪɡeɪt]',NULL,NULL,'代表；委托','n. 代表 v. 委托','n. a representative. v. to entrust to another.','de-(离开)+leg(派)+-ate → 派出去的人','源自拉丁语 delegatus。','High','She was a delegate at the conference. | He delegated the task to his assistant.',NULL,'delegates; delegated; delegating','同义：representative; assign 派生：delegation n.; delegation n.',NULL,NULL,NULL,NULL),
(2,49,'democratic','CET6','[ˌdeməˈkrætɪk]','[ˌdeməˈkrætɪk]',NULL,NULL,'民主的','adj. 民主的','adj. based on democracy.','demo(人民)+crat(统治)+-ic → 民治','源自希腊语 demokratia。','High','We live in a democratic country. | A democratic decision.',NULL,NULL,'同义：egalitarian 反义：authoritarian 派生：democracy n.; democrat n.',NULL,NULL,NULL,NULL),
(2,50,'differentiate','CET6','[ˌdɪfəˈrenʃieɪt]','[ˌdɪfəˈrenʃieɪt]',NULL,NULL,'区分；使不同','v. 区分；使不同','v. to recognize a difference; to make different.','different(不同)+-iate → 使不同','源自 different。','Mid','We must differentiate between the two. | The product is differentiated by quality.',NULL,'differentiates; differentiated; differentiating','同义：distinguish; differentiate 派生：differentiation n.; differential adj.',NULL,NULL,NULL,NULL),
(2,51,'dimension','CET6','[daɪˈmenʃn]','[daɪˈmenʃn]',NULL,NULL,'维度；尺寸','n. 维度；尺寸','n. a measurable extent; an aspect.','di-(通过)+mens(量)+-ion → 量度','源自拉丁语 dimensio。','High','The room has three dimensions. | We need to consider the political dimension.',NULL,'dimensions','同义：aspect; size 派生：dimensional adj.; multidimensional adj.',NULL,NULL,NULL,NULL);

-- ============================================================
-- 3. 演示用户（FSRS-Vocab 开发测试账号）
-- ============================================================
-- 密码统一为：demo123（BCrypt）
INSERT IGNORE INTO sys_user (id, email, nickname, password_hash, email_verified, status)
VALUES
  (1, 'dev@qq.com', '开发测试主账号', '$2a$10$nW1nDVXy1AIQ3KICANBrteXk.rndECTT1T94zfHgUqFPFhnrtWie6', 1, 1),
  (2, 'tester@qq.com', '开发测试副账号', '$2a$10$nW1nDVXy1AIQ3KICANBrteXk.rndECTT1T94zfHgUqFPFhnrtWie6', 1, 1),
  (3, 'observer@qq.com', '开发测试观察账号', '$2a$10$nW1nDVXy1AIQ3KICANBrteXk.rndECTT1T94zfHgUqFPFhnrtWie6', 1, 1);

-- ============================================================
-- 4. 演示用户设置（当前词书、每批数量、FSRS、学习步长、提前学习窗口）
-- ============================================================
INSERT IGNORE INTO user_settings (id, user_id, current_wordbook_id, group_size, fsrs_enabled, learning_steps, relearning_steps, learn_ahead_minutes)
VALUES
  (1, 1, 1, 20, 1, '10m,30m', '10m', 60),
  (2, 2, 1, 20, 1, '10m,30m', '10m', 60),
  (3, 3, 1, 20, 1, '10m,30m', '10m', 60);
-- 用户 2：允许跳过复习，用于测试「有到期复习仍可开新词」分支
UPDATE user_settings SET allow_skip_review = 1 WHERE user_id = 2;
-- 演示用户统一：提前学习窗口 60 分钟，便于本组内重学/学习步的卡在集中时间内连续出现、无需干等（对齐 Anki 体验）
UPDATE user_settings SET learn_ahead_minutes = 60 WHERE user_id IN (1, 2, 3);

-- ============================================================
-- 5. 演示用户单词状态（NEW/LEARNING/REVIEW 等）
-- ============================================================
-- 用户 1：2月3号学了一组 20 个单词并推进到复习，今天要复习；新学单词尚未选组。
-- 先清空用户 1 在当前词书下的旧状态，再插入 20 个 REVIEW（due 今天、learned 昨天），且带完整 fsrs_state，避免「有复习词但 fsrs 为空」导致点困难时被当空卡处理。
DELETE FROM user_word_state WHERE user_id = 1 AND word_id IN (SELECT word_id FROM dict_word WHERE wordbook_id = 1);
INSERT IGNORE INTO user_word_state (user_id, word_id, status, due_at, fsrs_state, last_grade, last_reviewed_at, learned_at, created_at, updated_at)
SELECT 1, dw.word_id, 'REVIEW',
       DATE_SUB(UTC_TIMESTAMP(), INTERVAL 1 HOUR),
       CONCAT('{"cardId":', dw.word_id + 1000, ',"state":"REVIEW","step":null,"stability":5.0,"difficulty":5.0,"due":"', DATE_FORMAT(DATE_SUB(UTC_TIMESTAMP(), INTERVAL 1 HOUR), '%Y-%m-%dT%H:%i:%s'), 'Z","lastReview":"', DATE_FORMAT(DATE_SUB(UTC_TIMESTAMP(), INTERVAL 1 DAY), '%Y-%m-%dT%H:%i:%s'), 'Z"}'),
       3, DATE_SUB(UTC_TIMESTAMP(), INTERVAL 1 DAY), DATE_SUB(UTC_TIMESTAMP(), INTERVAL 1 DAY),
       UTC_TIMESTAMP(), UTC_TIMESTAMP()
FROM dict_word dw WHERE dw.wordbook_id = 1 ORDER BY dw.seq_no LIMIT 20;

-- 用户 2：与 REVIEW 批次一致，有一条到期 REVIEW（individual），便于 STUDY_SYNC / STUDY_GRADE 测试；带 fsrs_state
INSERT IGNORE INTO user_word_state (user_id, word_id, status, due_at, fsrs_state, last_grade, last_reviewed_at, learned_at, created_at, updated_at)
SELECT 2, dw.word_id, 'REVIEW', DATE_SUB(UTC_TIMESTAMP(), INTERVAL 1 HOUR),
       CONCAT('{"cardId":', dw.word_id + 2000, ',"state":"REVIEW","step":null,"stability":5.0,"difficulty":5.0,"due":"', DATE_FORMAT(DATE_SUB(UTC_TIMESTAMP(), INTERVAL 1 HOUR), '%Y-%m-%dT%H:%i:%s'), 'Z","lastReview":"', DATE_FORMAT(DATE_SUB(UTC_TIMESTAMP(), INTERVAL 30 DAY), '%Y-%m-%dT%H:%i:%s'), 'Z"}'),
       2, DATE_SUB(UTC_TIMESTAMP(), INTERVAL 1 DAY), DATE_SUB(UTC_TIMESTAMP(), INTERVAL 30 DAY),
       UTC_TIMESTAMP(), UTC_TIMESTAMP()
FROM dict_word dw WHERE dw.wordbook_id = 1 AND dw.word = 'individual';

-- 用户 3：若干 REVIEW 状态（FSRS 状态用相对时间）
INSERT IGNORE INTO user_word_state
(user_id, word_id, status, due_at, fsrs_state, note, last_grade, last_reviewed_at, learned_at, created_at, updated_at)
SELECT
  3, w.word_id, 'REVIEW', DATE_SUB(UTC_TIMESTAMP(), INTERVAL 2 HOUR),
  CONCAT('{"cardId":', w.word_id + 1000, ',"state":"REVIEW","step":null,"stability":5.0,"difficulty":5.0,"due":"', DATE_FORMAT(DATE_SUB(UTC_TIMESTAMP(), INTERVAL 2 HOUR), '%Y-%m-%dT%H:%i:%s'), 'Z","lastReview":"', DATE_FORMAT(DATE_SUB(UTC_TIMESTAMP(), INTERVAL 2 DAY), '%Y-%m-%dT%H:%i:%s'), 'Z"}'),
  NULL, 3, DATE_SUB(UTC_TIMESTAMP(), INTERVAL 2 DAY), DATE_SUB(UTC_TIMESTAMP(), INTERVAL 60 DAY), UTC_TIMESTAMP(), UTC_TIMESTAMP()
FROM dict_word w WHERE w.word = 'consider' AND w.wordbook_id = 1 LIMIT 1;

INSERT IGNORE INTO user_word_state
(user_id, word_id, status, due_at, fsrs_state, note, last_grade, last_reviewed_at, learned_at, created_at, updated_at)
SELECT
  3, w.word_id, 'REVIEW', DATE_SUB(UTC_TIMESTAMP(), INTERVAL 1 HOUR),
  CONCAT('{"cardId":', w.word_id + 1000, ',"state":"REVIEW","step":null,"stability":5.0,"difficulty":5.0,"due":"', DATE_FORMAT(DATE_SUB(UTC_TIMESTAMP(), INTERVAL 1 HOUR), '%Y-%m-%dT%H:%i:%s'), 'Z","lastReview":"', DATE_FORMAT(DATE_SUB(UTC_TIMESTAMP(), INTERVAL 3 DAY), '%Y-%m-%dT%H:%i:%s'), 'Z"}'),
  NULL, 2, DATE_SUB(UTC_TIMESTAMP(), INTERVAL 3 DAY), DATE_SUB(UTC_TIMESTAMP(), INTERVAL 60 DAY), UTC_TIMESTAMP(), UTC_TIMESTAMP()
FROM dict_word w WHERE w.word = 'environment' AND w.wordbook_id = 1 LIMIT 1;

INSERT IGNORE INTO user_word_state
(user_id, word_id, status, due_at, fsrs_state, note, last_grade, last_reviewed_at, learned_at, created_at, updated_at)
SELECT
  3, w.word_id, 'REVIEW', DATE_SUB(UTC_TIMESTAMP(), INTERVAL 30 MINUTE),
  CONCAT('{"cardId":', w.word_id + 1000, ',"state":"REVIEW","step":null,"stability":5.0,"difficulty":5.0,"due":"', DATE_FORMAT(DATE_SUB(UTC_TIMESTAMP(), INTERVAL 30 MINUTE), '%Y-%m-%dT%H:%i:%s'), 'Z","lastReview":"', DATE_FORMAT(DATE_SUB(UTC_TIMESTAMP(), INTERVAL 4 DAY), '%Y-%m-%dT%H:%i:%s'), 'Z"}'),
  NULL, 4, DATE_SUB(UTC_TIMESTAMP(), INTERVAL 4 DAY), DATE_SUB(UTC_TIMESTAMP(), INTERVAL 60 DAY), UTC_TIMESTAMP(), UTC_TIMESTAMP()
FROM dict_word w WHERE w.word = 'individual' AND w.wordbook_id = 1 LIMIT 1;

-- ============================================================
-- 6. 演示学习批次（用户 1 无进行中组：新词未选组、复习未开组；用户 2 保留一个 REVIEW 组便于联调）
-- ============================================================
INSERT IGNORE INTO study_group (id, user_id, wordbook_id, group_type, group_size, status, total_count, done_count, started_at)
VALUES
  (2, 2, 1, 'REVIEW', 1, 'IN_PROGRESS', 1, 0, DATE_SUB(UTC_TIMESTAMP(), INTERVAL 5 MINUTE));

-- ============================================================
-- 7. 演示学习批次条目
-- ============================================================
INSERT IGNORE INTO study_group_item
(group_id, user_id, word_id, order_no, item_status, grade, reviewed_at, created_at, updated_at)
SELECT
  2, 2, w.word_id, 1, 'PENDING', 1, DATE_SUB(UTC_TIMESTAMP(), INTERVAL 1 MINUTE), UTC_TIMESTAMP(), UTC_TIMESTAMP()
FROM dict_word w WHERE w.word = 'individual' AND w.wordbook_id = 1 LIMIT 1;

-- ============================================================
-- 8. 演示复习日志（幂等与审计）
-- ============================================================
INSERT IGNORE INTO review_log
(user_id, word_id, group_id, request_id, rating, reviewed_at, prev_status, next_status, due_at_utc, response_json)
SELECT
  2, w.word_id, 2, 'fsrs-seed-req-1', 1, DATE_SUB(UTC_TIMESTAMP(), INTERVAL 1 MINUTE), 'RELEARNING', 'RELEARNING',
  UTC_TIMESTAMP(),
  CONCAT(
    '{"wordId":', w.word_id,
    ',"rating":1',
    ',"prevStatus":"RELEARNING"',
    ',"nextStatus":"RELEARNING"',
    ',"dueAt":"', DATE_FORMAT(UTC_TIMESTAMP(), '%Y-%m-%dT%H:%i:%s'), '"',
    ',"group":null}'
  )
FROM dict_word w WHERE w.word = 'individual' AND w.wordbook_id = 1 LIMIT 1;

-- ============================================================
-- 9. 演示每日统计（热力图与汇总）
-- ============================================================
-- 今日统计：供 GET /api/stats/today、DASHBOARD_SYNC 使用（用户 1 今日尚未学习，待复习）
INSERT IGNORE INTO user_daily_stats
(user_id, stat_date, new_done, review_done, again_count, hard_count, good_count, easy_count, created_at, updated_at)
VALUES
  (1, UTC_DATE(), 0, 0, 0, 0, 0, 0, UTC_TIMESTAMP(), UTC_TIMESTAMP()),
  (2, UTC_DATE(), 0, 1, 1, 0, 0, 0, UTC_TIMESTAMP(), UTC_TIMESTAMP());

-- 过去 7 日统计：供 GET /api/stats/heatmap、GET /api/stats/years 使用（热力图多日有格子、年份非空）
INSERT IGNORE INTO user_daily_stats
(user_id, stat_date, new_done, review_done, again_count, hard_count, good_count, easy_count, created_at, updated_at)
VALUES
  (1, DATE_SUB(UTC_DATE(), INTERVAL 1 DAY), 2, 3, 0, 1, 3, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP()),
  (1, DATE_SUB(UTC_DATE(), INTERVAL 2 DAY), 1, 5, 1, 0, 4, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP()),
  (1, DATE_SUB(UTC_DATE(), INTERVAL 3 DAY), 0, 4, 0, 1, 2, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP()),
  (1, DATE_SUB(UTC_DATE(), INTERVAL 4 DAY), 3, 2, 0, 0, 4, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP()),
  (1, DATE_SUB(UTC_DATE(), INTERVAL 5 DAY), 1, 6, 0, 2, 3, 2, UTC_TIMESTAMP(), UTC_TIMESTAMP()),
  (1, DATE_SUB(UTC_DATE(), INTERVAL 6 DAY), 0, 3, 1, 0, 2, 0, UTC_TIMESTAMP(), UTC_TIMESTAMP()),
  (1, DATE_SUB(UTC_DATE(), INTERVAL 7 DAY), 2, 4, 0, 0, 5, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP()),
  (2, DATE_SUB(UTC_DATE(), INTERVAL 1 DAY), 0, 2, 0, 0, 1, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP()),
  (2, DATE_SUB(UTC_DATE(), INTERVAL 2 DAY), 1, 1, 0, 0, 2, 0, UTC_TIMESTAMP(), UTC_TIMESTAMP()),
  (2, DATE_SUB(UTC_DATE(), INTERVAL 3 DAY), 0, 3, 1, 0, 1, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP()),
  (2, DATE_SUB(UTC_DATE(), INTERVAL 5 DAY), 2, 0, 0, 0, 2, 0, UTC_TIMESTAMP(), UTC_TIMESTAMP()),
  (2, DATE_SUB(UTC_DATE(), INTERVAL 7 DAY), 1, 2, 0, 1, 1, 1, UTC_TIMESTAMP(), UTC_TIMESTAMP());
